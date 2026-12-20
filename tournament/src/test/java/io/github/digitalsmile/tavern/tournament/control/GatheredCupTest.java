package io.github.digitalsmile.tavern.tournament.control;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.tavern.tournament.play.SeriesPlayer;
import io.github.digitalsmile.tavern.tournament.score.SeriesPoints;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A multiplayer Cup on the Tournament Controller (game-flow 7.5, ADR 0202): several people, Characters and byes.
@Tag("data")
class GatheredCupTest {

    private static final CardData DATA = CardData.standard();
    private static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    private static final SeriesPlayer PLAYER = new SeriesPlayer(ENGINE, CharacterLineups.standard(),
            new CharacterChoices(DeckStrengths.standard()), 0.02, null);
    private static final SeriesPoints POINTS = new SeriesPoints(new MatchReader(ENGINE, DATA.pool()));

    private static Entrant seat(String id) {
        return new Entrant.Seated(Roster.standard().find(id).orElseThrow());
    }

    @Test
    void aGatheredCupKeepsItsCharactersInSeedOrderAndFitsItsBracket() {
        var seeded = List.<Entrant>of(seat("josta"), new Entrant.Person(0), seat("raymond-maarloeve"), Entrant.BYE);
        var rules = new CupRules(4, new FieldRule.Gathered(), BracketKind.KNOCKOUT, SeriesFormat.BO1);
        var cup = Cup.gathered(rules, 9, seeded);
        assertEquals(List.of("josta", "raymond-maarloeve"), cup.characters().stream().map(c -> c.id()).toList());
        assertEquals(List.of(), cup.othersPending(), "josta has the bye; the person meets raymond");
        assertEquals(1, cup.peoplesPending().size());
        assertThrows(IllegalArgumentException.class, () -> new Cup(rules, 9, cup.characters().reversed(),
                cup.bracket()), "the Characters in seed order");
        assertThrows(IllegalArgumentException.class, () -> Cup.gathered(new CupRules(8, new FieldRule.Gathered(),
                BracketKind.KNOCKOUT, SeriesFormat.BO1), 9, seeded), "a field of the Bracket's size");
        assertEquals(StrengthTier.T2, Cup.tier(new Entrant.Person(0), StrengthTier.T2));
        assertThrows(IllegalArgumentException.class, () -> Cup.tier(Entrant.BYE, StrengthTier.T2));
    }

    @Test
    void theControllerPlaysTheCharactersSeriesAndTakesEveryPersonsFromOutside() throws InterruptedException {
        // given: a league of two people and two Characters
        var people = List.<Entrant>of(new Entrant.Person(0), new Entrant.Person(1));
        var seeded = List.<Entrant>of(seat("josta"), people.get(0), seat("raymond-maarloeve"), people.get(1));
        var rules = new CupRules(4, new FieldRule.Gathered(), BracketKind.LEAGUE, SeriesFormat.BO1);
        var heard = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var controller = new TournamentController(Cup.gathered(rules, 4, seeded), PLAYER, POINTS, executor);
            controller.listen(heard::incrementAndGet);
            controller.start();
            // when: each round's people's Series are recorded once the Characters' are over
            while (!controller.cup().over()) {
                controller.awaitOthers();
                for (var fixture : controller.cup().peoplesPending()) {
                    controller.record(fixture, new SeriesOutcome(Side.A, 1, 0, 100, 0));
                }
            }
            // then: six Series, one between the Characters, each heard
            var cup = controller.cup();
            assertEquals(6, cup.bracket().played().size());
            assertEquals(1, controller.watched().size());
            assertEquals(6, heard.get());
            assertEquals(List.of(), controller.failures());
            assertTrue(cup.bonus(cup.bracket().standings().getFirst()) > 0);
            assertEquals(Placing.WINNER, cup.bracket().placing(cup.bracket().standings().getFirst()));
        }
    }

    @Test
    void aCupOfPeopleAloneCountsItsBonusAsT1s() {
        var seeded = List.<Entrant>of(new Entrant.Person(0), new Entrant.Person(1), new Entrant.Person(2), Entrant.BYE);
        var rules = new CupRules(4, new FieldRule.Gathered(), BracketKind.KNOCKOUT, SeriesFormat.BO1);
        var cup = Cup.gathered(rules, 1, seeded);
        while (!cup.over()) {
            cup = cup.record(cup.peoplesPending().getFirst(), new SeriesOutcome(Side.A, 1, 0, 100, 0));
        }
        assertEquals(500, cup.bonus(seeded.getFirst()));
    }
}
