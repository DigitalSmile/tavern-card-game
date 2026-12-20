package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.host.fixture.Eventually;
import io.github.digitalsmile.tavern.host.fixture.PassivePlayer;
import io.github.digitalsmile.tavern.host.fixture.WaitingPlayer;
import io.github.digitalsmile.tavern.host.match.Verdict.Applied;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.client.MatchClient;
import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A player who loses the connection comes back to their Seat (game-flow 7.5, ADR 0198).
@Tag("data")
class ReconnectTest {

    private final Engine engine = Tables.engine();
    private final Identity ann = Identity.create("Ann");
    private final Identity bob = Identity.create("Bob");
    private final List<AutoCloseable> open = new ArrayList<>();

    @AfterEach
    void closeAll() throws Exception {
        for (var closeable : open.reversed()) {
            closeable.close();
        }
    }

    private final ManualClock clock = new ManualClock();

    private MatchServer server(Duration grace) throws IOException {
        var server = MatchServer.builder(engine, Tables.setup(11)).remote(Seat.FIRST, ann.id())
                .remote(Seat.SECOND, bob.id()).cards(Tables.FINGERPRINT).viewSeed(5).verifyViews(true).grace(grace).clock(clock)
                .start();
        open.add(server);
        return server;
    }

    private MatchClient join(MatchServer server, Identity who, PlayerOccupant player) throws IOException {
        var client = MatchClient.join(Tables.joining(server.address(), who), player);
        open.add(client);
        return client;
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(Tables.SECONDS, TimeUnit.SECONDS);
    }

    @Test
    void aPlayerComesBackToTheLatestTableAndTheOpenPrompt() throws Exception {
        var server = server(Duration.ofSeconds(30));
        var before = new WaitingPlayer();
        var first = join(server, ann, before);
        join(server, bob, new PassivePlayer());
        var asked = before.nextPrompt();
        var seen = before.views.getLast();
        first.close();
        // when Ann joins again, from a new client
        var after = new WaitingPlayer();
        var second = join(server, ann, after);
        // then she has her Seat, the table as she left it and the same question
        assertEquals(Viewer.FIRST, await(second.welcome()));
        var again = after.nextPrompt();
        assertEquals(asked, again);
        assertEquals(List.of(seen), after.views);
        assertInstanceOf(Applied.class, await(second.submit(again.legalActions().getFirst())));
        second.concede();
        assertEquals(OptionalInt.of(0), await(server.finished()).conceded());
    }

    @Test
    void stepsMissedWhileAwayAreSkippedForTheLatestTable() throws Exception {
        var server = server(Duration.ofSeconds(30));
        var before = new WaitingPlayer();
        var a = join(server, ann, before);
        join(server, bob, new PassivePlayer());
        // Ann keeps her hand, then passes and leaves at once: Bob passes too and a new round starts
        Prompt asked;
        while (true) {
            asked = before.nextPrompt();
            var legal = asked.legalActions();
            var pass = legal.stream().filter(action -> action instanceof Pass).findFirst();
            if (pass.isPresent()) {
                assertInstanceOf(Applied.class, await(a.submit(pass.get())));
                a.close();
                break;
            }
            var keep = legal.stream().filter(action -> action instanceof EndMulligan).findFirst().orElse(legal.getFirst());
            assertInstanceOf(Applied.class, await(a.submit(keep)));
        }
        // when Ann comes back
        var after = new WaitingPlayer();
        join(server, ann, after);
        var again = after.nextPrompt();
        // then she gets one View, the newest, past the steps she missed, and the question of round 2
        assertEquals(1, after.views.size());
        var latest = after.views.getFirst();
        assertTrue(latest.sequence() > asked.sequence() + 1, latest.sequence() + " after " + asked.sequence());
        assertEquals(2, latest.snapshot().round());
        assertEquals(latest.sequence(), again.sequence());
    }

    @Test
    void aNewConnectionOfTheSamePersonReplacesTheOld() throws Exception {
        var server = server(Duration.ofSeconds(30));
        var old = join(server, ann, new WaitingPlayer());
        join(server, bob, new PassivePlayer());
        assertEquals(Viewer.FIRST, await(old.welcome()));
        var fresh = new WaitingPlayer();
        var replacing = join(server, ann, fresh);
        assertEquals(Viewer.FIRST, await(replacing.welcome()));
        fresh.nextPrompt();
        Eventually.until(old::closed, "the old connection closed");
    }

    @Test
    void afterTheGraceTheSeatIsLost() throws Exception {
        var grace = Duration.ofSeconds(30);
        var server = server(grace);
        var waiting = new WaitingPlayer();
        var a = join(server, ann, waiting);
        join(server, bob, new PassivePlayer());
        assertEquals(Viewer.FIRST, await(a.welcome()));
        // the match is on once Ann sees its opening
        Eventually.until(() -> !waiting.views.isEmpty(), "the match's opening");
        a.close();
        // the grace passes on the test's clock once the server has heard Ann leave (ADR 0209)
        Eventually.until(() -> {
            clock.advance(grace);
            return server.finished().isDone();
        }, "the forfeit after the grace");
        assertEquals(OptionalInt.of(0), await(server.finished()).conceded());
        // the server takes nobody once its match is over
        assertThrows(IOException.class, () -> join(server, ann, new WaitingPlayer()));
    }
}
