package io.github.digitalsmile.tavern.net.lobby.deck;

import io.github.digitalsmile.tavern.net.fixture.RunCards;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Illegal;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.Invalid;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotAPayment;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotOwned;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotPredefined;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.SameFaction;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.UnknownCard;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.UnknownDeck;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.WrongCount;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ForeignFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.Holding;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class LineupCheckTest {

    private static final SeriesFormat BO3_ONE_BAN = new SeriesFormat(3, 3, 1);

    private final DeckPool pool = DeckPool.standard();
    private final LineupCheck check = new LineupCheck(Tables.DATA.pool(), pool, RuleSet.STANDARD);
    private final GameSetup classic = GameSetup.series(Mode.CLASSIC, BO3_ONE_BAN);
    private final GameSetup modern = GameSetup.series(Mode.MODERN, BO3_ONE_BAN);

    private DeckList list(String id) {
        return pool.find(id).orElseThrow().list();
    }

    private List<LineupProblem> problems(Checked checked) {
        return assertInstanceOf(Illegal.class, checked).problems();
    }

    @Test
    void classicTakesPredefinedDecksOfThreeFactions() {
        var lineup = assertInstanceOf(Legal.class, check.check(classic, List.of(new Predefined("nr-siege"),
                new Predefined("ng-knights"), new Predefined("sk-alchemy")))).lineup();
        assertEquals(List.of("nr-siege", "ng-knights", "sk-alchemy"), lineup.decks().stream().map(deck -> deck.id()).toList());
    }

    @Test
    void classicRefusesABuiltDeckAndAnUnknownOne() {
        var problems = problems(check.check(classic, List.of(new Built("Mine", list("nr-siege")),
                new Predefined("ng-nothing"), new Predefined("sk-alchemy"))));
        assertEquals(List.of(new NotPredefined(0), new UnknownDeck(1, "ng-nothing")), problems);
    }

    @Test
    void aLineupHasTheFormatsCountOfDecksOfOtherFactions() {
        assertEquals(List.of(new WrongCount(2, 3)), problems(check.check(classic,
                List.of(new Predefined("nr-siege"), new Predefined("ng-knights")))));
        assertEquals(List.of(new SameFaction(1, Faction.NORTHERN_REALMS)), problems(check.check(classic,
                List.of(new Predefined("nr-siege"), new Predefined("nr-knights"), new Predefined("sk-alchemy")))));
    }

    @Test
    void modernTakesABuiltDeckThatKeepsTheRules() {
        var built = new Built("My Siege", list("nr-siege"));
        var lineup = assertInstanceOf(Legal.class, check.check(modern, List.of(built, new Predefined("ng-knights"),
                new Predefined("sk-alchemy")))).lineup();
        var deck = lineup.decks().getFirst();
        assertEquals("built-northern_realms", deck.id());
        assertEquals("My Siege", deck.name("en"));
        assertEquals(Faction.NORTHERN_REALMS, deck.faction());
    }

    @Test
    void modernRefusesABuiltDeckThatBreaksTheRules() {
        var siege = list("nr-siege");
        var short_ = new DeckList(siege.leaderId(), siege.stratagemId(), siege.cardIds().subList(0, 10));
        var withUnknown = new DeckList(siege.leaderId(), siege.stratagemId(), append(siege.cardIds(), 999_999_999));
        var problems = problems(check.check(modern, List.of(new Built("Short", short_), new Built("Odd", withUnknown),
                new Predefined("sk-alchemy"))));
        assertTrue(problems.contains(new UnknownCard(1, 999_999_999)), problems.toString());
        assertTrue(problems.stream().anyMatch(problem -> problem instanceof Invalid(int deck, TooFewCards _) && deck == 0),
                problems.toString());
    }

    @Test
    void offFactionNoneRefusesAnotherFactionsCard() {
        var siege = list("nr-siege");
        var knights = list("ng-knights");
        var mixed = new ArrayList<>(siege.cardIds());
        mixed.set(mixed.size() - 1, knights.cardIds().getLast());
        var none = modern.withOffFaction(OffFaction.NONE);
        var built = List.<DeckChoice>of(new Built("Mixed", new DeckList(siege.leaderId(), siege.stratagemId(), mixed)),
                new Predefined("ng-knights"), new Predefined("sk-alchemy"));
        assertTrue(problems(check.check(none, built)).stream()
                .anyMatch(problem -> problem instanceof Invalid(int _, ForeignFaction _)));
        assertInstanceOf(Legal.class, check.check(modern, built), "free mixes factions");
    }

    @Test
    void theFallbackIsTheStarterDecks() {
        for (var format : List.of(SeriesFormat.BO1, SeriesFormat.BO3, BO3_ONE_BAN, SeriesFormat.BO5)) {
            for (var setup : List.of(GameSetup.series(Mode.CLASSIC, format), GameSetup.series(Mode.MODERN, format))) {
                var fallback = check.fallback(setup);
                assertEquals(format.lineup(), fallback.size());
                assertInstanceOf(Legal.class, check.check(setup, fallback));
                assertTrue(fallback.stream().allMatch(choice -> ((Predefined) choice).id().endsWith("-starter")));
            }
        }
    }

    @Test
    void aRunTakesDecksBuiltFromTheStarterPoolAtAPersonsStartingAllowance() {
        // ADR 0231
        var run = RunCards.check();
        for (var offFaction : List.of(OffFaction.FREE, OffFaction.NONE)) {
            for (var format : List.of(SeriesFormat.BO1, SeriesFormat.BO3)) {
                var setup = GameSetup.run(BracketKind.LEAGUE, 3, format).withOffFaction(offFaction);
                var fallback = run.fallback(setup);
                assertEquals(format.lineup(), fallback.size());
                assertTrue(fallback.stream().allMatch(choice -> choice instanceof Built), fallback.toString());
                var legal = assertInstanceOf(Legal.class, run.check(setup, fallback), offFaction + " " + format);
                assertEquals(Optional.empty(), legal.pot());
            }
        }
        var setup = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1);
        var siege = problems(run.check(setup, List.of(new Predefined("nr-siege"))));
        assertTrue(siege.stream().anyMatch(problem -> problem instanceof NotOwned(int deck, int _, int _, int _)
                && deck == 0), "a Predefined deck holds cards the Starter pool does not: " + siege);
        assertThrows(IllegalStateException.class, () -> check.check(setup, List.of(new Predefined("nr-siege"))),
                "a host that plays no run");
    }

    @Test
    void aRunsLineupComesWithAPaymentIntoThePotOutOfItsUnboundCards() {
        var run = RunCards.check();
        var setup = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO1);
        var decks = List.<DeckChoice>of(RunCards.starting(setup, "nr-siege"));
        var lineup = assertInstanceOf(Legal.class, run.check(setup, decks)).lineup();
        var collection = RunCards.SUPPORT.person(lineup);
        var options = RunCards.SUPPORT.stakeChoices().options(Band.I, collection.unbound());
        assertTrue(!options.isEmpty(), "a starting deck pays a band I card");
        var paid = assertInstanceOf(Legal.class, run.check(setup, decks, Optional.of(options.getFirst())));
        assertEquals(Optional.of(options.getFirst()), paid.pot());
        var bound = collection.bound().copies().keySet().iterator().next();
        assertEquals(List.of(new NotAPayment(Stake.of(bound))),
                problems(run.check(setup, decks, Optional.of(Stake.of(bound)))), "a Conscript is Bound");
        var off = setup.withTerms(setup.terms().withStakes(StakeRules.OFF));
        assertEquals(List.of(new NotAPayment(options.getFirst())),
                problems(run.check(off, decks, Optional.of(options.getFirst()))), "no Pot without Stakes");
        assertEquals(List.of(new NotAPayment(options.getFirst())), problems(check.check(modern,
                List.of(new Predefined("nr-siege"), new Predefined("ng-knights"), new Predefined("sk-alchemy")),
                Optional.of(options.getFirst()))), "no Pot under open");
    }

    @Test
    void aLaterCupChecksCurrentOwnershipAndAllowanceAndAcceptsAStoredPayment() {
        var run = RunCards.check();
        var setup = GameSetup.run(BracketKind.KNOCKOUT, 4, SeriesFormat.BO1);
        var decks = List.<DeckChoice>of(RunCards.starting(setup, "nr-siege"));
        var lineup = assertInstanceOf(Legal.class, run.check(setup, decks)).lineup();
        var collection = RunCards.SUPPORT.person(lineup);
        var stock = collection.all();
        var stakes = RunCards.SUPPORT.stakeChoices();
        var extra = RunCards.SUPPORT.collectible().stream().map(CardDef::id)
                .filter(id -> stock.of(id) == 0)
                .filter(id -> stakes.valid(Stake.of(id), setup.terms().stakes().pot(), CardStock.EMPTY.plus(List.of(id))))
                .findFirst().orElseThrow();
        var payment = Optional.of(Stake.of(extra));
        assertEquals(List.of(new NotAPayment(payment.orElseThrow())), problems(run.check(setup, decks, payment)));

        var carried = new CardCollection(collection.bound(), collection.unbound().plus(List.of(extra)));
        var holding = new Holding(carried, setup.terms().allowances().person());
        var checked = assertInstanceOf(Legal.class, run.check(setup, decks, payment, Optional.of(holding)));
        assertEquals(payment, checked.pot());

        var empty = new Holding(new CardCollection(CardStock.EMPTY, CardStock.EMPTY), 1);
        var rejected = problems(run.check(setup, decks, payment, Optional.of(empty)));
        assertTrue(rejected.stream().anyMatch(NotOwned.class::isInstance));
        assertTrue(rejected.stream().anyMatch(problem -> problem instanceof Invalid(int _, ProvisionsExceeded _)));
        assertTrue(rejected.contains(new NotAPayment(payment.orElseThrow())));
    }

    @Test
    void aLaterFallbackRebuildsThePreviousDeckFromTheCurrentCollection() {
        var setup = GameSetup.run(BracketKind.KNOCKOUT, 4, SeriesFormat.BO1);
        var original = pool.find("nr-siege").orElseThrow();
        var holding = RunCards.SUPPORT.starting(setup.terms().allowances());

        assertTrue(!holding.collection().missing(original.list()).isEmpty());
        var rebuilt = RunCards.check().fallback(setup, Lineup.of(original), holding).orElseThrow().decks().getFirst();
        assertEquals(original.id(), rebuilt.id());
        assertEquals(original.list().leaderId(), rebuilt.list().leaderId());
        assertEquals(List.of(), RunCards.SUPPORT.deckCheck().problems(rebuilt.deck(Tables.DATA.pool()), holding,
                setup.offFaction()));
    }

    private static List<Integer> append(List<Integer> ids, int id) {
        var copy = new ArrayList<>(ids);
        copy.add(id);
        return copy;
    }
}
