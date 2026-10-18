package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.net.fixture.ManualClock;
import io.github.digitalsmile.gwent.net.fixture.Tables;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyPhase;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.server.HostThread;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.Socket;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Deck phase on the lobby's thread, its deck timer on a clock the test moves (ADR 0209).
@Tag("data")
class DeckPhaseTest {

    private static final Engine ENGINE = Tables.engine();
    private static final GameSetup SETUP = GameSetup.series(Mode.CLASSIC, new SeriesFormat(3, 3, 1));
    private static final List<DeckChoice> ANNS = List.of(new Predefined("nr-siege"), new Predefined("ng-knights"),
            new Predefined("sk-alchemy"));
    private static final List<DeckChoice> BOBS = List.of(new Predefined("mo-carapace"), new Predefined("st-elves"),
            new Predefined("ng-control"));

    private final ManualClock clock = new ManualClock();
    private final List<RuntimeException> broke = new CopyOnWriteArrayList<>();
    private final AtomicInteger changed = new AtomicInteger();
    private final AtomicInteger done = new AtomicInteger();
    private HostThread thread;
    private LobbyGathering gathering;
    private DeckPhase decks;
    private Member ann;
    private Member bob;

    @BeforeEach
    void setUp() throws IOException {
        thread = new HostThread("decks", broke::add, clock);
        gathering = new LobbyGathering(UUID.randomUUID(), SETUP, List.of());
        ann = new Member(UUID.randomUUID(), "Ann", connection());
        bob = new Member(UUID.randomUUID(), "Bob", connection());
        gathering.add(ann);
        gathering.add(bob);
        var check = new LineupCheck(ENGINE.catalog(), DeckPool.standard(), RuleSet.STANDARD);
        // the lobby plays once every Lineup is in, as its launcher does
        decks = new DeckPhase(SETUP, check, thread, clock, gathering, changed::incrementAndGet, () -> {
            done.incrementAndGet();
            gathering.phase(LobbyPhase.PLAYING);
        });
    }

    @AfterEach
    void tearDown() {
        thread.close();
        assertEquals(List.of(), broke);
    }

    /// A connection that is never started: what the phase sends to it is queued only.
    private static Connection<ClientMessage, ServerMessage> connection() throws IOException {
        return new Connection<>(new Socket(), Protocol.codec(ENGINE.catalog()), ClientMessage.class,
                ServerMessage.class, Protocol.CLIENT_FRAME_LIMIT);
    }

    /// Runs `task` on the lobby's thread, after everything posted before it, and returns what it gave.
    private <T> T on(Supplier<T> task) throws Exception {
        var answer = new CompletableFuture<T>();
        thread.post(() -> answer.complete(task.get()));
        return answer.get(10, TimeUnit.SECONDS);
    }

    private void on(Runnable task) throws Exception {
        on(() -> {
            task.run();
            return true;
        });
    }

    @Test
    void openingClearsTheLineupsAndRunsTheDeckTimer() throws Exception {
        on(() -> decks.open());

        assertEquals(LobbyPhase.DECKS, gathering.phase());
        assertEquals(1, changed.get(), "everyone sees the phase");
        assertEquals(Optional.of(GameSetup.DECK_TIMER), on(decks::left));
        clock.advance(Duration.ofMinutes(2));
        assertEquals(Optional.of(GameSetup.DECK_TIMER.minusMinutes(2)), on(decks::left));
        assertEquals(0, done.get());
    }

    @Test
    void theLastLegalLineupEndsThePhase() throws Exception {
        on(() -> decks.open());

        on(() -> decks.submit(ann, ANNS, Optional.empty()));
        assertTrue(ann.hasLineup());
        assertEquals(2, changed.get(), "everyone sees that Ann's is in");
        on(() -> decks.submit(bob, BOBS.subList(0, 2), Optional.empty()));
        assertFalse(bob.hasLineup(), "two decks are refused");
        assertEquals(2, changed.get(), "only Bob hears of it");
        on(() -> decks.submit(bob, BOBS, Optional.empty()));

        assertTrue(bob.hasLineup());
        assertEquals(1, done.get());
        assertEquals(Optional.empty(), on(decks::left), "no deadline once every Lineup is in");
        clock.advance(GameSetup.DECK_TIMER);
        on(() -> { });
        assertEquals(1, done.get(), "the timer of a phase that ended does nothing");
    }

    @Test
    void whenTheDeckTimerRunsOutWhoeverHasNoLineupGetsTheStarterDecks() throws Exception {
        on(() -> decks.open());
        on(() -> decks.submit(ann, ANNS, Optional.empty()));
        var anns = ann.lineup().orElseThrow();

        clock.advance(GameSetup.DECK_TIMER.minusSeconds(1));
        on(() -> { });
        assertEquals(0, done.get(), "not yet");
        clock.advance(Duration.ofSeconds(1));
        on(() -> { });

        assertEquals(1, done.get());
        assertSame(anns, ann.lineup().orElseThrow(), "Ann keeps hers");
        assertTrue(bob.hasLineup());
        assertEquals(Optional.empty(), on(decks::left));
    }

    @Test
    void openingAgainStartsTheTimerAfreshAndForgetsTheLineups() throws Exception {
        on(() -> decks.open());
        on(() -> decks.submit(ann, ANNS, Optional.empty()));
        clock.advance(Duration.ofMinutes(4));

        on(() -> decks.open());
        assertFalse(ann.hasLineup());
        assertEquals(Optional.of(GameSetup.DECK_TIMER), on(decks::left));
        clock.advance(Duration.ofMinutes(2));
        on(() -> { });
        assertEquals(0, done.get(), "the first timer was cancelled");
        clock.advance(Duration.ofMinutes(3));
        on(() -> { });
        assertEquals(1, done.get());
    }
}
