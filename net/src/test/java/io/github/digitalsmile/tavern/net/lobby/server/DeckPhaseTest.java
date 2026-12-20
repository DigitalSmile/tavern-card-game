package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.RunCards;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.server.HostThread;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.Socket;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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
    private final AtomicReference<Optional<Holdings>> carried = new AtomicReference<>();
    private HostThread thread;
    private LobbyGathering gathering;
    private DeckPhase decks;
    private Member ann;
    private Member bob;

    @BeforeEach
    void setUp() throws IOException {
        thread = new HostThread("decks", broke::add, clock);
        ann = new Member(UUID.randomUUID(), "Ann", connection());
        bob = new Member(UUID.randomUUID(), "Bob", connection());
        phase(SETUP, new LineupCheck(ENGINE.catalog(), DeckPool.standard(), RuleSet.STANDARD));
    }

    private void phase(GameSetup setup, LineupCheck check) {
        gathering = new LobbyGathering(UUID.randomUUID(), setup, List.of());
        gathering.add(ann);
        gathering.add(bob);
        // the lobby plays once every Lineup is in, as its launcher does
        decks = new DeckPhase(setup, check, thread, clock, gathering, changed::incrementAndGet, holdings -> {
            carried.set(holdings);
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

    @Test
    void laterCupCommitsPendingLineupsTogetherAndTheTimerKeepsALegalOldLineup() throws Exception {
        var holdings = nextCupHoldings();
        var oldAnn = ann.lineup().orElseThrow();
        var oldBob = bob.lineup().orElseThrow();
        var changedAnn = new Built("Ann's next Cup", oldAnn.decks().getFirst().list());
        on(() -> decks.open(holdings));

        assertFalse(on(() -> decks.submitted(ann)));
        assertFalse(on(() -> decks.submitted(bob)));
        on(() -> decks.submit(ann, List.of(changedAnn), Optional.empty()));
        assertTrue(on(() -> decks.submitted(ann)));
        assertSame(oldAnn, ann.lineup().orElseThrow(), "rejoining Ann can still see the previous Cup's Lineup");
        assertEquals(0, done.get());

        clock.advance(GameSetup.DECK_TIMER);
        on(() -> { });

        assertEquals("Ann's next Cup", ann.lineup().orElseThrow().decks().getFirst().name("en"));
        assertEquals(oldBob, bob.lineup().orElseThrow());
        assertEquals(Optional.empty(), bob.pot());
        assertEquals(Optional.of(holdings), carried.get());
        assertEquals(1, done.get());
    }

    @Test
    void laterCupRemainsOpenWithoutATimerWhenAnOwnedFallbackIsImpossible() throws Exception {
        var missing = new CardCollection(CardStock.EMPTY, CardStock.EMPTY);
        var holdings = nextCupHoldings().with(new Entrant.Person(1), missing);
        var oldBob = bob.lineup().orElseThrow();
        on(() -> decks.open(holdings));
        clock.advance(GameSetup.DECK_TIMER);
        on(() -> { });

        assertEquals(LobbyPhase.DECKS, gathering.phase());
        assertEquals(Optional.empty(), on(decks::left));
        assertTrue(on(() -> decks.submitted(ann)));
        assertFalse(on(() -> decks.submitted(bob)));
        assertSame(oldBob, bob.lineup().orElseThrow());
        assertEquals(0, done.get());
    }

    private Holdings nextCupHoldings() {
        var setup = GameSetup.run(BracketKind.KNOCKOUT, 4, SeriesFormat.BO1);
        var check = RunCards.check();
        phase(setup, check);
        var anns = assertInstanceOf(Legal.class, check.check(setup, List.of(RunCards.starting(setup, "nr-siege"))))
                .lineup();
        var bobs = assertInstanceOf(Legal.class, check.check(setup, List.of(RunCards.starting(setup, "mo-carapace"))))
                .lineup();
        var annCollection = RunCards.SUPPORT.person(anns);
        var bobCollection = RunCards.SUPPORT.person(bobs);
        ann.lineup(anns);
        var oldPot = RunCards.SUPPORT.stakeChoices().options(setup.terms().stakes().pot(), bobCollection.unbound())
                .getFirst();
        bob.lineup(bobs, Optional.of(oldPot));
        return Holdings.people(setup.terms().allowances(),
                Map.of(new Entrant.Person(0).id(), annCollection, new Entrant.Person(1).id(), bobCollection));
    }
}
