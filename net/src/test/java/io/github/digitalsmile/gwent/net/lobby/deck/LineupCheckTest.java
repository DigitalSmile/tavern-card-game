package io.github.digitalsmile.gwent.net.lobby.deck;

import io.github.digitalsmile.gwent.net.fixture.Tables;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Illegal;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.Invalid;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.NotPredefined;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.SameFaction;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.UnknownCard;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.UnknownDeck;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.WrongCount;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.DeckViolation.ForeignFaction;
import io.github.digitalsmile.gwent.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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

    private static List<Integer> append(List<Integer> ids, int id) {
        var copy = new ArrayList<>(ids);
        copy.add(id);
        return copy;
    }
}
