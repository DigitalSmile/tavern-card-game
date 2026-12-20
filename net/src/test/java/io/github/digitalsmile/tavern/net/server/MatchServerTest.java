package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.host.fixture.Eventually;
import io.github.digitalsmile.tavern.host.fixture.PassivePlayer;
import io.github.digitalsmile.tavern.host.fixture.WaitingPlayer;
import io.github.digitalsmile.tavern.host.match.MatchHost;
import io.github.digitalsmile.tavern.host.match.Verdict.Applied;
import io.github.digitalsmile.tavern.host.match.Verdict.Rejected;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.client.MatchClient;
import io.github.digitalsmile.tavern.net.client.RefusedException;
import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.RawClient;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Answered;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Welcome;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class MatchServerTest {

    private static final long SEED = 7;
    private static final long VIEW_SEED = 99;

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

    private <T extends AutoCloseable> T keep(T closeable) {
        open.add(closeable);
        return closeable;
    }

    private MatchServer twoSeats() throws IOException {
        return keep(MatchServer.builder(engine, Tables.setup(SEED)).remote(Seat.FIRST, ann.id())
                .remote(Seat.SECOND, bob.id()).cards(Tables.FINGERPRINT).viewSeed(VIEW_SEED).verifyViews(true).start());
    }

    private MatchClient join(MatchServer server, Identity who, PlayerOccupant player) throws IOException {
        return keep(MatchClient.join(Tables.joining(server.address(), who), player));
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(Tables.SECONDS, TimeUnit.SECONDS);
    }

    @Test
    void twoRemotePlayersPlayAsTheyWouldInProcess() throws Exception {
        // given the same match in-process
        var first = new RandomPlayer(1);
        var second = new RandomPlayer(2);
        var spectator = new ArrayList<View>();
        var local = MatchHost.builder(engine, Tables.setup(SEED)).seat(Seat.FIRST, first).seat(Seat.SECOND, second)
                .watch(Viewer.SPECTATOR, spectator::add).viewSeed(VIEW_SEED).start();
        local.run(10_000);
        // when two clients play it on a server, a spectator watching from the start
        var server = twoSeats();
        var watched = new CopyOnWriteArrayList<View>();
        var watcher = keep(MatchClient.watch(Tables.joining(server.address(), Identity.create("Eve")), watched::add));
        assertEquals(Viewer.SPECTATOR, await(watcher.welcome()));
        var remoteSecond = new RandomPlayer(2);
        var remoteFirst = new RandomPlayer(1);
        var b = join(server, bob, remoteSecond);
        var a = join(server, ann, remoteFirst);
        var replay = await(server.finished());
        // then every Seat saw what it sees in-process, and both got the replay
        assertEquals(Viewer.FIRST, await(a.welcome()));
        assertEquals(Viewer.SECOND, await(b.welcome()));
        assertEquals(local.replay(), replay);
        assertEquals(replay, await(a.replay()));
        assertEquals(replay, await(b.replay()));
        assertEquals(first.views(), remoteFirst.views());
        assertEquals(second.views(), remoteSecond.views());
        awaitClosed(watcher);
        assertEquals(spectator, watched);
    }

    @Test
    void theServerPlaysACharactersSeat() throws Exception {
        var server = keep(MatchServer.builder(engine, Tables.setup(SEED)).remote(Seat.FIRST)
                .character(Seat.SECOND, new RandomAgent(5)).cards(Tables.FINGERPRINT).start());
        var client = join(server, ann, new RandomPlayer(3));
        var replay = await(server.finished());
        assertEquals(Viewer.FIRST, await(client.welcome()));
        assertEquals(replay, await(client.replay()));
        assertEquals(OptionalInt.empty(), replay.conceded());
        assertTrue(replay.actions().size() > 10);
    }

    @Test
    void aCharacterThinkingOnOtherThreadsPlaysAsOnTheServers() throws Exception {
        // ADR 0202: the same seeds, the same match, wherever the Character's search runs
        var inline = keep(MatchServer.builder(engine, Tables.setup(SEED)).remote(Seat.FIRST)
                .character(Seat.SECOND, new RandomAgent(5)).viewSeed(SEED).cards(Tables.FINGERPRINT).start());
        join(inline, ann, new RandomPlayer(3));
        var expected = await(inline.finished());
        try (var threads = Executors.newFixedThreadPool(2)) {
            var thinking = keep(MatchServer.builder(engine, Tables.setup(SEED)).remote(Seat.FIRST)
                    .character(Seat.SECOND, new RandomAgent(5)).viewSeed(SEED).thinking(threads)
                    .cards(Tables.FINGERPRINT).start());
            var client = join(thinking, ann, new RandomPlayer(3));
            assertEquals(expected, await(thinking.finished()));
            assertEquals(expected, await(client.replay()));
        }
    }

    @Test
    void anIntentIsCheckedBeforeItIsApplied() throws Exception {
        var server = twoSeats();
        var waiting = new WaitingPlayer();
        var a = join(server, ann, waiting);
        join(server, bob, new PassivePlayer());
        var prompt = waiting.nextPrompt();
        assertEquals(Optional.of(prompt), a.prompt());
        // no card has this alias
        var refused = await(a.submit(new Mulligan(-5)));
        assertInstanceOf(Rejected.class, refused);
        assertEquals(Optional.of(prompt), a.prompt(), "a refused Intent leaves the prompt open");
        // a legal one is applied, and then there is nothing to answer
        assertInstanceOf(Applied.class, await(a.submit(prompt.legalActions().getFirst())));
        assertTrue(a.prompt().isEmpty() || a.prompt().get().sequence() > prompt.sequence());
    }

    @Test
    void anIntentForAnOldPromptIsRejected() throws Exception {
        var server = twoSeats();
        join(server, bob, new PassivePlayer());
        try (var raw = new RawClient(server.address())) {
            raw.send(new Hello(Protocol.VERSION, ann, Tables.FINGERPRINT, false));
            assertEquals(new Welcome(Viewer.FIRST), raw.next().orElseThrow());
            Asked asked = null;
            while (asked == null) {
                if (raw.next().orElseThrow() instanceof Asked prompt) {
                    asked = prompt;
                }
            }
            var action = asked.prompt().legalActions().getFirst();
            raw.send(new Act(asked.prompt().sequence() + 1, action));
            assertInstanceOf(Rejected.class, nextAnswer(raw));
            raw.send(new Act(asked.prompt().sequence(), action));
            assertInstanceOf(Applied.class, nextAnswer(raw));
            // the same answer again is for a prompt already answered
            raw.send(new Act(asked.prompt().sequence(), action));
            assertInstanceOf(Rejected.class, nextAnswer(raw));
        }
    }

    private static Object nextAnswer(RawClient raw) throws IOException {
        while (true) {
            if (raw.next().orElseThrow() instanceof Answered(var verdict)) {
                return verdict;
            }
        }
    }

    @Test
    void aClientOfAnotherProtocolOrOtherCardsIsRefused() throws Exception {
        var server = twoSeats();
        try (var raw = new RawClient(server.address())) {
            raw.send(new Hello(Protocol.VERSION + 1, ann, Tables.FINGERPRINT, false));
            assertInstanceOf(Refused.class, raw.next().orElseThrow());
            assertTrue(raw.next().isEmpty(), "closed after the refusal");
        }
        try (var raw = new RawClient(server.address())) {
            raw.send(new Hello(Protocol.VERSION, ann, "0".repeat(64), false));
            assertInstanceOf(Refused.class, raw.next().orElseThrow());
        }
    }

    @Test
    void aSeatKeptForSomeoneIsNotGivenToAnother() throws Exception {
        var server = twoSeats();
        var stranger = join(server, Identity.create("Mallory"), new PassivePlayer());
        var failure = assertThrows(ExecutionException.class, () -> await(stranger.welcome()));
        assertInstanceOf(RefusedException.class, failure.getCause());
    }

    @Test
    void aPlayerWhoLeavesBeforeTheStartFreesTheSeat() throws Exception {
        // the second Seat is kept for Bob, so nobody else can start the match
        var server = keep(MatchServer.builder(engine, Tables.setup(SEED)).remote(Seat.FIRST).remote(Seat.SECOND, bob.id())
                .cards(Tables.FINGERPRINT).start());
        var early = join(server, ann, new PassivePlayer());
        assertEquals(Viewer.FIRST, await(early.welcome()));
        early.close();
        // the Seat is free once the server heard of it
        var seat = Eventually.value(() -> {
            try {
                var other = join(server, Identity.create("Cid"), new WaitingPlayer());
                return Optional.of(await(other.welcome()));
            } catch (ExecutionException refused) {
                assertInstanceOf(RefusedException.class, refused.getCause());
                return Optional.empty();
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        }, "the free Seat");
        assertEquals(Viewer.FIRST, seat);
    }

    @Test
    void aPlayerWhoLeavesTheMatchForfeitsItAfterTheGrace() throws Exception {
        var grace = Duration.ofSeconds(30);
        var clock = new ManualClock();
        var server = keep(MatchServer.builder(engine, Tables.setup(SEED)).remote(Seat.FIRST, ann.id())
                .remote(Seat.SECOND, bob.id()).cards(Tables.FINGERPRINT).grace(grace).clock(clock).start());
        var waiting = new WaitingPlayer();
        var a = join(server, ann, waiting);
        var b = join(server, bob, new PassivePlayer());
        waiting.nextPrompt();
        a.close();
        // just short of the grace from now, which is no later than when the server hears Ann leave (ADR 0209)
        clock.advance(grace.minusMillis(1));
        assertFalse(server.finished().isDone(), "forfeited before the grace ran out");
        Eventually.until(() -> {
            clock.advance(grace);
            return server.finished().isDone();
        }, "the forfeit after the grace");
        var replay = await(server.finished());
        assertEquals(OptionalInt.of(0), replay.conceded());
        assertEquals(replay, await(b.replay()));
    }

    @Test
    void aPlayerConcedesOverTheWire() throws Exception {
        var server = twoSeats();
        var waiting = new WaitingPlayer();
        var a = join(server, ann, waiting);
        join(server, bob, new PassivePlayer());
        waiting.nextPrompt();
        a.concede();
        assertEquals(OptionalInt.of(0), await(server.finished()).conceded());
        assertEquals(OptionalInt.of(0), await(a.replay()).conceded());
        var last = waiting.views.getLast();
        assertTrue(last.snapshot().isOver());
    }

    @Test
    void aSpectatorWhoComesLateStartsFromTheLatestTable() throws Exception {
        var server = twoSeats();
        var waiting = new WaitingPlayer();
        var a = join(server, ann, waiting);
        join(server, bob, new PassivePlayer());
        var prompt = waiting.nextPrompt();
        await(a.submit(prompt.legalActions().getFirst()));
        waiting.nextPrompt();
        try (var raw = new RawClient(server.address())) {
            raw.send(new Hello(Protocol.VERSION, Identity.create("Eve"), Tables.FINGERPRINT, true));
            assertEquals(new Welcome(Viewer.SPECTATOR), raw.next().orElseThrow());
            var first = assertInstanceOf(Shown.class, raw.next().orElseThrow()).view();
            assertEquals(Viewer.SPECTATOR, first.viewer());
            assertEquals(waiting.views.getLast().sequence(), first.sequence());
        }
    }

    @Test
    void garbageOrAnOversizedFrameEndsTheConnection() throws Exception {
        var server = twoSeats();
        try (var raw = new RawClient(server.address())) {
            raw.sendText("{\"@type\":\"Hello\",\"protocol\":\"one\"}");
            assertTrue(raw.next().isEmpty());
        }
        try (var raw = new RawClient(server.address())) {
            raw.sendText("not json");
            assertTrue(raw.next().isEmpty());
        }
        try (var raw = new RawClient(server.address())) {
            var length = Protocol.CLIENT_FRAME_LIMIT + 1;
            raw.sendBytes(new byte[]{(byte) (length >>> 24), (byte) (length >>> 16), (byte) (length >>> 8), (byte) length});
            assertTrue(raw.next().isEmpty());
        }
        // an Intent before the Hello
        try (var raw = new RawClient(server.address())) {
            raw.send(new Act(0, new Mulligan(1)));
            assertInstanceOf(Refused.class, raw.next().orElseThrow());
            assertTrue(raw.next().isEmpty());
        }
        // and the server still takes its players
        var a = join(server, ann, new RandomPlayer(1));
        join(server, bob, new RandomPlayer(2));
        await(server.finished());
        assertEquals(Viewer.FIRST, await(a.welcome()));
    }

    private static void awaitClosed(MatchClient client) {
        Eventually.until(client::closed, "the client closed");
    }
}
