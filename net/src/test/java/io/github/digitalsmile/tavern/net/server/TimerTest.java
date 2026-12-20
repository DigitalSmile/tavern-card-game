package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.host.clock.TimerRules;
import io.github.digitalsmile.tavern.host.fixture.Eventually;
import io.github.digitalsmile.tavern.host.fixture.WaitingPlayer;
import io.github.digitalsmile.tavern.host.match.MatchHost;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.net.client.MatchClient;
import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.RawClient;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Expired;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Released;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Welcome;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The turn and mulligan timers (game-flow 7.5, ADR 0198).
@Tag("data")
class TimerTest {

    private static final Duration TURN = Duration.ofMillis(120);
    private static final Duration MULLIGAN = Duration.ofMillis(80);

    private final Engine engine = Tables.engine();
    private final ManualClock clock = new ManualClock();

    @Test
    void aMatchNobodyAnswersIsPlayedOutByItsTimeouts() throws Exception {
        try (var server = MatchServer.builder(engine, Tables.setup(21)).remote(Seat.FIRST).remote(Seat.SECOND)
                .cards(Tables.FINGERPRINT).verifyViews(true)
                .timers(new TimerRules(Optional.of(TURN), Optional.of(MULLIGAN))).clock(clock).start();
             var raw = new RawClient(server.address());
             var bob = MatchClient.join(Tables.joining(server.address(), Identity.create("Bob")), new WaitingPlayer())) {
            bob.welcome().get(Tables.SECONDS, TimeUnit.SECONDS);
            raw.send(new Hello(Protocol.VERSION, Identity.create("Ann"), Tables.FINGERPRINT, false));
            // the clock moves only once Ann has sat down: before, the show-up time would forfeit her Seat
            assertInstanceOf(Welcome.class, raw.next().orElseThrow(() -> new AssertionError("Ann was not seated")));
            // nobody answers: the test moves the clock a mulligan's time on whenever a timer is set (ADR 0209)
            Thread.ofVirtual().start(() -> {
                try {
                    while (!server.finished().isDone()) {
                        if (clock.awaitWaiting(Duration.ofMillis(20))) {
                            clock.advance(MULLIGAN);
                        }
                    }
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            });
            int asked = 0;
            int expired = 0;
            while (true) {
                var message = raw.next().orElseThrow(() -> new AssertionError("closed before the replay"));
                if (message instanceof Asked(var prompt, var timeLeft)) {
                    asked++;
                    var limit = prompt.legalActions().stream().anyMatch(a -> a instanceof EndMulligan) ? MULLIGAN : TURN;
                    assertTrue(timeLeft.isPresent(), "a prompt with a timer says its time");
                    assertTrue(timeLeft.get().compareTo(limit) <= 0, timeLeft.get() + " of " + limit);
                } else if (message instanceof Expired _) {
                    expired++;
                } else if (message instanceof Released _) {
                    break;
                }
            }
            var replay = server.finished().get(Tables.SECONDS, TimeUnit.SECONDS);
            assertEquals(asked, expired, "every prompt ran out");
            assertTrue(asked > 5, asked + " prompts");
            assertEquals(OptionalInt.empty(), replay.conceded());
            assertTrue(replay.actions().size() > expired, "the other Seat was played for too");
        }
    }

    @Test
    void anAnswerInTimeIsNotPlayedFor() throws Exception {
        var seed = 23L;
        var local = MatchHost.builder(engine, Tables.setup(seed)).seat(Seat.FIRST, new RandomPlayer(1))
                .seat(Seat.SECOND, new RandomPlayer(2)).viewSeed(seed).start();
        local.run(10_000);
        var ann = Identity.create("Ann");
        var bob = Identity.create("Bob");
        try (var server = MatchServer.builder(engine, Tables.setup(seed)).remote(Seat.FIRST, ann.id())
                .remote(Seat.SECOND, bob.id()).cards(Tables.FINGERPRINT).viewSeed(seed)
                .timers(TimerRules.multiplayer(Optional.of(TimerRules.TURN_CHOICES.getFirst()))).start();
             var a = MatchClient.join(Tables.joining(server.address(), ann), new RandomPlayer(1));
             var b = MatchClient.join(Tables.joining(server.address(), bob), new RandomPlayer(2))) {
            assertEquals(local.replay(), server.finished().get(Tables.SECONDS, TimeUnit.SECONDS));
            assertEquals(local.replay(), a.replay().get(Tables.SECONDS, TimeUnit.SECONDS));
            assertTrue(b.deadline().isEmpty());
        }
    }

    @Test
    void theClientKnowsWhenItsTimeRunsOut() throws Exception {
        var turn = Duration.ofSeconds(30);
        try (var server = MatchServer.builder(engine, Tables.setup(25)).remote(Seat.FIRST).remote(Seat.SECOND)
                .cards(Tables.FINGERPRINT).timers(new TimerRules(Optional.of(turn), Optional.of(turn))).clock(clock)
                .start()) {
            var ann = new WaitingPlayer();
            var bob = new WaitingPlayer();
            try (var a = MatchClient.join(Tables.joining(server.address(), Identity.create("Ann")), ann);
                 var b = MatchClient.join(Tables.joining(server.address(), Identity.create("Bob")), bob)) {
                var before = Instant.now();
                Instant deadline = Eventually.value(() -> a.deadline().or(b::deadline), "a prompt with its deadline");
                assertTrue(deadline.isAfter(before), deadline + " before " + before);
                assertTrue(!deadline.isAfter(Instant.now().plus(turn)), deadline + " too late");
            }
        }
    }
}
