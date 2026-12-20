package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.host.fixture.WaitingPlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.client.MatchClient;
import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// A Seat nobody takes in time forfeits the match (game-flow 7.5, ADR 0198). The show-up time passes on a clock
/// the test moves (ADR 0209), only once Ann sits down.
@Tag("data")
class NoShowTest {

    private static final Duration SHOW_UP = Duration.ofMillis(300);

    private final Engine engine = Tables.engine();
    private final ManualClock clock = new ManualClock();

    @Test
    void anEmptySeatForfeits() throws Exception {
        try (var server = MatchServer.builder(engine, Tables.setup(31)).remote(Seat.FIRST).remote(Seat.SECOND)
                .cards(Tables.FINGERPRINT).showUp(SHOW_UP).clock(clock).start();
             var ann = MatchClient.join(Tables.joining(server.address(), Identity.create("Ann")), new WaitingPlayer())) {
            assertEquals(Viewer.FIRST, ann.welcome().get(Tables.SECONDS, TimeUnit.SECONDS));
            assertFalse(server.finished().isDone(), "before the show-up time");
            clock.advance(SHOW_UP);
            var replay = server.finished().get(Tables.SECONDS, TimeUnit.SECONDS);
            assertEquals(OptionalInt.of(Seat.SECOND.player()), replay.conceded());
            assertEquals(0, replay.actions().size());
            assertEquals(replay, ann.replay().get(Tables.SECONDS, TimeUnit.SECONDS));
        }
    }

    @Test
    void aMatchNobodyCameToIsVoid() throws Exception {
        try (var server = MatchServer.builder(engine, Tables.setup(31)).remote(Seat.FIRST).remote(Seat.SECOND)
                .cards(Tables.FINGERPRINT).showUp(SHOW_UP).clock(clock).start()) {
            clock.advance(SHOW_UP);
            var failure = assertThrows(ExecutionException.class,
                    () -> server.finished().get(Tables.SECONDS, TimeUnit.SECONDS));
            var noShow = assertInstanceOf(NoShowException.class, failure.getCause());
            assertEquals(Set.of(Seat.FIRST, Seat.SECOND), noShow.seats());
        }
    }

    @Test
    void aCharacterAlwaysShowsUpSoItsAbsentOpponentForfeits() throws Exception {
        // ADR 0232: a Character's Seat is taken, so the match is not void
        try (var server = MatchServer.builder(engine, Tables.setup(31)).remote(Seat.FIRST)
                .character(Seat.SECOND, new RandomAgent(1)).cards(Tables.FINGERPRINT).showUp(SHOW_UP).clock(clock)
                .start()) {
            clock.advance(SHOW_UP);
            var replay = server.finished().get(Tables.SECONDS, TimeUnit.SECONDS);
            assertEquals(OptionalInt.of(Seat.FIRST.player()), replay.conceded());
        }
    }
}
