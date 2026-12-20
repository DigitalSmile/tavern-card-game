package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.fixture.RunCards;
import io.github.digitalsmile.tavern.net.fixture.ScriptedLobbyPlayer;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.EntrantView;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.client.LobbyClient;
import io.github.digitalsmile.tavern.net.lobby.cup.CupSeriesStatus;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotNow;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotOwned;
import io.github.digitalsmile.tavern.net.lobby.save.FileGameStore;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesStep;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A multiplayer `run` over the network (game-flow 7.5 and scenario 5 in part, ADR 0231): starting decks from the
/// Starter pool, the Pot paid in, Stakes per Series, everyone's cards and allowances on the host.
@Tag("data")
class RunCupTest {

    private static final Entrant.Person ANN = new Entrant.Person(0);
    private static final Entrant.Person BOB = new Entrant.Person(1);

    private final Identity ann = Identity.create("Ann");
    private final Identity bob = Identity.create("Bob");
    private final List<AutoCloseable> open = new ArrayList<>();

    @AfterEach
    void closeAll() throws Exception {
        for (var closeable : open.reversed()) {
            closeable.close();
        }
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(Tables.SECONDS, TimeUnit.SECONDS);
    }

    /// A lobby whose Characters play at a fiftieth of their Budgets: the run's rules are checked, not their strength.
    private LobbyServer lobby(GameSetup setup) throws IOException {
        return start(LobbyServer.builder(setup, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, ann.id()));
    }

    private LobbyServer start(LobbyServer.Builder builder) throws IOException {
        var server = builder.cards(Tables.FINGERPRINT).seed(31).verifyViews(true).characters(0.02, null)
                .collectible(Tables.COLLECTIBLE).start();
        open.add(server);
        return server;
    }

    private LobbyClient join(LobbyServer server, Identity who, ScriptedLobbyPlayer player) throws IOException {
        var client = LobbyClient.join(Tables.joining(server.address(), who), 1000, player, player);
        player.attach(client);
        open.add(client);
        return client;
    }

    @Test
    void aLeagueOfAnnBobAndJostaPlaysForStakesAndThePotAndTheHostHoldsEveryonesCards() throws Exception {
        // given: a run league of three, best of one; Ann stakes her cheapest card, Bob declines every Stake
        var setup = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta")));
        var server = lobby(setup);
        var annPlays = new ScriptedLobbyPlayer(3);
        var bobPlays = new ScriptedLobbyPlayer(4);
        bobPlays.staking(_ -> Optional.empty());
        var a = join(server, ann, annPlays);
        var b = join(server, bob, bobPlays);
        annPlays.lobby.await(view -> view.entrants().size() == 3);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        // when: Ann's Predefined deck is refused, her starting deck taken with a band I card for the Pot; Bob pays
        // nothing
        var refused = await(a.submit(List.of(new Predefined("nr-siege"))));
        assertTrue(refused.stream().anyMatch(problem -> problem instanceof NotOwned), refused.toString());
        var annDeck = RunCards.starting(setup, "nr-siege");
        var bobDeck = RunCards.starting(setup, "ng-knights");
        var annLineup = assertInstanceOf(Legal.class, RunCards.check().check(setup, List.of(annDeck))).lineup();
        var bobLineup = assertInstanceOf(Legal.class, RunCards.check().check(setup, List.of(bobDeck))).lineup();
        var annPays = RunCards.SUPPORT.stakeChoices().options(Band.I, RunCards.SUPPORT.person(annLineup).unbound())
                .getFirst();
        assertEquals(List.of(), await(a.submit(List.of(annDeck), Optional.of(annPays))));
        assertEquals(List.of(), await(b.submit(List.of(bobDeck))));
        var result = await(server.cup());

        // then: three Series, Bob's played for nothing, Ann's against Josta for the Stakes both could cover
        assertEquals(3, result.cup().bracket().played().size());
        assertEquals(List.of(), result.failures());
        result.people().forEach((fixture, series) -> {
            if (fixture.has(BOB)) {
                assertEquals(new Escrow.Unstaked(Escrow.Why.DECLINED), series.escrow(), fixture.toString());
            } else {
                assertFalse(series.escrow() instanceof Escrow.Unstaked(var why) && why != Escrow.Why.NO_SHARED_BAND,
                        series.escrow().toString());
            }
        });
        // the loser's Stake went to the winner (with this seed Ann and Josta both cover band IV)
        var annVsJosta = result.people().entrySet().stream().filter(entry -> !entry.getKey().has(BOB)).findFirst()
                .orElseThrow();
        var fixture = annVsJosta.getKey();
        var held = assertInstanceOf(Escrow.Held.class, annVsJosta.getValue().escrow());
        var winnerSide = annVsJosta.getValue().winner().orElseThrow();
        var lost = winnerSide == Side.A ? held.b() : held.a();
        for (int card : lost.cards()) {
            assertTrue(result.holdings().orElseThrow().ledger().contains(new Transfer(card,
                    fixture.entrant(winnerSide.other()).id(), fixture.entrant(winnerSide).id())), "card " + card);
        }
        // the Pot went to those who paid in: Ann and Josta, never Bob
        var josta = Roster.standard().find("josta").orElseThrow();
        assertTrue(result.payout().stream().map(Transfer::card).toList().containsAll(annPays.cards()));
        assertTrue(result.payout().stream().allMatch(transfer -> transfer.from().equals(Transfer.POT)));
        assertTrue(result.payout().stream().noneMatch(transfer -> transfer.to().equals(BOB.id())));
        // no card was made or lost: every Unbound card is someone's
        var holdings = result.holdings().orElseThrow();
        int before = RunCards.SUPPORT.person(annLineup).unbound().size()
                + RunCards.SUPPORT.person(bobLineup).unbound().size()
                + RunCards.SUPPORT.collection(josta).unbound().size();
        assertEquals(before, holdings.entrants().values().stream()
                .mapToInt(holding -> holding.collection().unbound().size()).sum());
        // each Series won added 2 to its winner's allowance, the Cup 4 more
        var allowances = setup.terms().allowances();
        var bracket = result.cup().bracket();
        var winner = bracket.standings().getFirst();
        for (var entrant : List.<Entrant>of(ANN, BOB, new Entrant.Seated(josta))) {
            int won = (int) bracket.played().stream().filter(played -> played.fixture().has(entrant)
                    && played.fixture().entrant(played.outcome().winner()).equals(entrant)).count();
            int start = entrant instanceof Entrant.Seated ? allowances.start(josta.tier(), allowances.person())
                    : allowances.person();
            assertEquals(allowances.grown(start, won, entrant.equals(winner)), holdings.of(entrant).allowance(),
                    entrant.id());
        }
        // each person heard what they hold, the last time as the host holds it
        ScriptedLobbyPlayer.await(() -> !annPlays.holdings.isEmpty() && annPlays.holdings.getLast().collection()
                .equals(holdings.of(ANN).collection()), "Ann's holding");
        ScriptedLobbyPlayer.await(() -> !bobPlays.holdings.isEmpty() && bobPlays.holdings.getLast().allowance()
                == holdings.of(BOB).allowance(), "Bob's holding");
        // every Series view showed its Stakes, and the Stake step came first
        assertTrue(annPlays.series.stream().allMatch(view -> view.stakes().isPresent()));
        assertTrue(bobPlays.series.stream().anyMatch(view -> view.step() == SeriesStep.STAKES
                && !view.stakes().orElseThrow().options().isEmpty()), "Bob was asked to stake");
        // the Cup's view shows the Pot paid out
        ScriptedLobbyPlayer.await(() -> !annPlays.cups.isEmpty() && annPlays.cups.getLast().over(), "the Cup over");
        var last = annPlays.cups.getLast();
        var pot = last.pot().orElseThrow();
        int annIndex = last.you();
        int bobIndex = last.entrants().stream().map(entrant -> entrant.name()).toList().indexOf("Bob");
        assertTrue(pot.payers().contains(annIndex));
        assertFalse(pot.payers().contains(bobIndex));
        assertEquals(pot.cards().size(), pot.taken().values().stream().mapToInt(List::size).sum());
    }

    @Test
    void theOwnerStartsAndSavesAnotherCupWithTheSamePeopleAndTheirHoldings(@TempDir Path saves) throws Exception {
        var clock = new ManualClock();
        var deckTime = Duration.ofSeconds(1);
        var setup = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta")))
                .withDeckTimer(Optional.of(deckTime));
        var store = new FileGameStore(saves);
        var server = start(LobbyServer.builder(setup, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, ann.id())
                .clock(clock).store(store));
        var annPlays = new ScriptedLobbyPlayer(3);
        var bobPlays = new ScriptedLobbyPlayer(4);
        annPlays.staking(_ -> Optional.empty());
        bobPlays.staking(_ -> Optional.empty());
        annPlays.holdIn(1);
        var a = join(server, ann, annPlays);
        var b = join(server, bob, bobPlays);
        annPlays.lobby.await(view -> view.entrants().size() == 3);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        var annDeck = RunCards.starting(setup, "nr-siege");
        var annLineup = assertInstanceOf(Legal.class, RunCards.check().check(setup, List.of(annDeck))).lineup();
        var annPays = RunCards.SUPPORT.stakeChoices().cheapest(Band.I, RunCards.SUPPORT.person(annLineup).unbound());
        assertTrue(annPays.isPresent());
        assertEquals(List.of(), await(a.submit(List.of(annDeck), annPays)));
        assertEquals(List.of(), await(b.submit(List.of(RunCards.starting(setup, "ng-knights")))));
        ScriptedLobbyPlayer.await(annPlays::holding, "Ann holding her second Series");
        ScriptedLobbyPlayer.await(() -> !annPlays.cups.isEmpty() && annPlays.cups.getLast().series().stream()
                .filter(series -> series.status() == CupSeriesStatus.PLAYED).count() == 2, "the final Series");
        var tooLate = server.pause();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.PAUSING);
        annPlays.release();
        var failed = assertThrows(ExecutionException.class, () -> await(tooLate));
        assertEquals("the Cup ended before it paused", failed.getCause().getMessage());
        assertEquals(List.of(), store.names());
        var first = await(server.cup());
        assertEquals(first, await(server.cup(0)));
        var firstHoldings = first.holdings().orElseThrow();
        assertFalse(firstHoldings.ledger().isEmpty());
        var next = server.cup(1);
        assertFalse(next.isDone());
        bobPlays.lobby.await(view -> view.phase() == LobbyPhase.OVER);
        int bobViews = bobPlays.lobby.seen.size();
        b.start();
        ScriptedLobbyPlayer.await(() -> bobPlays.lobby.seen.size() > bobViews, "the answer to Bob's Start");
        assertEquals(LobbyPhase.OVER, bobPlays.lobby.seen.getLast().phase());

        b.close();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.OVER && !view.entrants().get(1).present());
        int absentViews = annPlays.lobby.seen.size();
        a.start();
        ScriptedLobbyPlayer.await(() -> annPlays.lobby.seen.size() > absentViews, "the answer while Bob is away");
        assertEquals(LobbyPhase.OVER, annPlays.lobby.seen.getLast().phase());

        var bobReturns = new ScriptedLobbyPlayer(5);
        bobReturns.staking(_ -> Optional.empty());
        var rejoined = join(server, bob, bobReturns);
        assertEquals(1, bobReturns.lobby.await(view -> view.phase() == LobbyPhase.OVER).you());
        rejoined.ready(true);
        bobReturns.lobby.await(view -> view.phase() == LobbyPhase.OVER
                && view.entrants().stream().allMatch(entrant -> entrant.present() && entrant.ready()));
        ScriptedLobbyPlayer.await(() -> !bobReturns.holdings.isEmpty(), "Bob's holdings after reconnecting");
        var bobHeld = bobReturns.holdings.getLast();
        assertEquals(firstHoldings.of(BOB).collection(), bobHeld.collection());
        assertEquals(firstHoldings.of(BOB).allowance(), bobHeld.allowance());
        var annHeldDeck = annPlays.holdings.getLast().decks().getFirst();

        a.start();
        bobReturns.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        var foreign = await(rejoined.submit(List.of(new Built(annHeldDeck.name(), annHeldDeck.list()))));
        assertTrue(foreign.stream().anyMatch(NotOwned.class::isInstance), foreign.toString());
        var bobPays = RunCards.SUPPORT.stakeChoices().cheapest(Band.I, bobHeld.collection().unbound());
        assertTrue(bobPays.isPresent());
        var bobDeck = bobHeld.decks().getFirst();
        assertEquals(List.of(), await(rejoined.submit(List.of(new Built(bobDeck.name(), bobDeck.list())), bobPays)));
        bobReturns.holdIn(0);
        clock.advance(deckTime);
        ScriptedLobbyPlayer.await(bobReturns::holding, "Bob holding his first Match in the new Cup");
        var pausing = server.pause();
        bobReturns.lobby.await(view -> view.phase() == LobbyPhase.PAUSING);
        bobReturns.release();
        var saved = await(pausing);
        await(server.closed());
        assertTrue(next.isCompletedExceptionally());
        var file = store.load(store.names().getFirst());
        assertEquals(saved, file);
        assertEquals(List.of(ann.id(), bob.id()), file.people().stream().map(SavedGame.Person::id).toList());
        assertEquals(annHeldDeck.list(), file.people().getFirst().lineup().getFirst().list());
        assertTrue(file.cup().pot().contains(new SavedGame.Paid(BOB.id(), bobPays.orElseThrow())));

        var loaded = start(LobbyServer.resume(file, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD));
        var annResumes = new ScriptedLobbyPlayer(6);
        var bobResumes = new ScriptedLobbyPlayer(7);
        annResumes.staking(_ -> Optional.empty());
        bobResumes.staking(_ -> Optional.empty());
        var a2 = join(loaded, ann, annResumes);
        var b2 = join(loaded, bob, bobResumes);
        a2.ready(true);
        b2.ready(true);
        annResumes.lobby.await(view -> view.phase() == LobbyPhase.PAUSED
                && view.entrants().stream().allMatch(entrant -> entrant.present() && entrant.ready()));
        a2.start();
        var second = await(loaded.cup());

        assertNotEquals(first.cup().seed(), second.cup().seed());
        assertEquals(file.cup().seed(), second.cup().seed());
        assertEquals(3, second.cup().bracket().played().size());
        assertEquals(List.of(), second.failures());
        file.cup().ended().forEach(done -> assertTrue(second.people().containsValue(done.result())));
        var carried = second.holdings().orElseThrow();
        int carriedTransfers = firstHoldings.ledger().size();
        assertEquals(firstHoldings.ledger(), carried.ledger().subList(0, carriedTransfers));
        assertTrue(carried.ledger().subList(carriedTransfers, carried.ledger().size()).containsAll(
                bobPays.orElseThrow().cards().stream().map(card -> new Transfer(card, BOB.id(), Transfer.POT)).toList()));
        assertEquals(firstHoldings.of(ANN).collection(), carried.of(ANN).collection());
        var bracket = second.cup().bracket();
        for (var entrant : bracket.standings()) {
            int won = (int) bracket.played().stream().filter(played -> played.fixture().has(entrant)
                    && played.fixture().entrant(played.outcome().winner()).equals(entrant)).count();
            assertEquals(setup.terms().allowances().grown(firstHoldings.of(entrant).allowance(), won,
                    entrant.equals(bracket.standings().getFirst())), carried.of(entrant).allowance(), entrant.id());
        }
        ScriptedLobbyPlayer.await(() -> !bobResumes.cups.isEmpty() && bobResumes.cups.getLast().over(),
                "the second Cup over");
        var view = bobResumes.cups.getLast();
        assertEquals("Bob", view.entrants().get(view.you()).name());
        var pot = view.pot().orElseThrow();
        assertTrue(pot.payers().contains(view.you()));
        int annIndex = view.entrants().stream().map(entrant -> entrant.name()).toList().indexOf("Ann");
        assertFalse(pot.payers().contains(annIndex));
        assertEquals(annHeldDeck.list(), annResumes.holdings.getLast().decks().getFirst().list());
    }

    @Test
    void whoeverDoesNotStakeInTimePutsTheCheapestStakeAndARepairWaitsForTheCup() throws Exception {
        // given: a run league of three on a clock the test moves; Bob never answers a Stake
        var clock = new ManualClock();
        var setup = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1)
                .withCharacters(List.of(new CharacterPick.Named("josta")));
        var server = LobbyServer.builder(setup, Tables.engine(), DeckPool.standard(), RuleSet.STANDARD, ann.id())
                .cards(Tables.FINGERPRINT).seed(31).verifyViews(true).characters(0.02, null)
                .collectible(Tables.COLLECTIBLE).clock(clock).choiceTime(Duration.ofSeconds(1)).start();
        open.add(server);
        var annPlays = new ScriptedLobbyPlayer(3);
        var bobPlays = new ScriptedLobbyPlayer(4);
        bobPlays.ignoreStakes();
        var a = join(server, ann, annPlays);
        var b = join(server, bob, bobPlays);
        annPlays.lobby.await(view -> view.entrants().size() == 3);
        a.ready(true);
        b.ready(true);
        annPlays.lobby.await(view -> view.entrants().stream().allMatch(EntrantView::ready));
        a.start();
        annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
        var annDeck = RunCards.starting(setup, "nr-siege");
        // a repair before the Cup is refused
        assertEquals(List.of(new NotNow()), await(a.repair("built-northern_realms", annDeck.list())));
        assertEquals(List.of(), await(a.submit(List.of(annDeck))));
        assertEquals(List.of(), await(b.submit(List.of(RunCards.starting(setup, "ng-knights")))));
        // when: each time Bob is asked to stake, his time runs out
        var cup = server.cup();
        while (!cup.isDone()) {
            var last = bobPlays.series.isEmpty() ? null : bobPlays.series.getLast();
            if (last != null && last.step() == SeriesStep.STAKES && !last.chosen().get(last.you())) {
                clock.advance(Duration.ofSeconds(1));
            }
            Thread.sleep(10);
        }
        var result = await(cup);
        // then: Bob's Series were played for the cheapest Stake he could put, the first he was offered
        var asked = bobPlays.series.stream().filter(seen -> seen.step() == SeriesStep.STAKES)
                .map(seen -> seen.stakes().orElseThrow()).filter(stakes -> stakes.band().isPresent()).toList();
        var bobsSeries = result.people().entrySet().stream().filter(entry -> entry.getKey().has(BOB)).toList();
        assertEquals(2, bobsSeries.size());
        for (var entry : bobsSeries) {
            if (entry.getValue().escrow() instanceof Escrow.Held held) {
                var bobs = entry.getKey().a().equals(BOB) ? held.a() : held.b();
                assertTrue(asked.stream().anyMatch(stakes -> stakes.options().getFirst().equals(bobs)
                        && RunCards.SUPPORT.stakeChoices().cheapest(stakes.band().get(), stakes.offered())
                        .equals(Optional.of(bobs))), bobs + " of " + asked);
            } else {
                assertEquals(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND), entry.getValue().escrow());
            }
        }
        assertTrue(bobsSeries.stream().anyMatch(entry -> entry.getValue().escrow() instanceof Escrow.Held));
        // and once the Cup is over there is nothing to repair a deck for
        assertEquals(List.of(new NotNow()), await(a.repair("built-northern_realms", annDeck.list())));
    }
}
