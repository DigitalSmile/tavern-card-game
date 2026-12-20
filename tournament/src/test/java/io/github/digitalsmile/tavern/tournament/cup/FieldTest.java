package io.github.digitalsmile.tavern.tournament.cup;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Cup's rules and field (game-flow 7.3, ADR 0167).
class FieldTest {

    private static final Roster ROSTER = Roster.standard();

    private static CharacterProfile character(String id) {
        return ROSTER.find(id).orElseThrow();
    }

    @Test
    void thePresetsAreGameFlows() {
        var tavern = CupPreset.TAVERN_CUP.rules();
        assertEquals(8, tavern.field());
        assertEquals(new FieldRule.ByTier(new TierRange(StrengthTier.T1, StrengthTier.T2)), tavern.rule());
        assertEquals(SeriesFormat.BO1, tavern.format());
        assertEquals(SeriesFormat.BO3, CupPreset.HIGH_STAKES.rules().format());
        assertEquals(16, CupPreset.MASTERS.rules().field());
        assertEquals(SeriesFormat.BO5, CupPreset.MASTERS.rules().format());
        for (var preset : CupPreset.values()) {
            assertEquals(BracketKind.KNOCKOUT, preset.rules().bracket());
        }
    }

    @Test
    void aCustomCupKeepsToGameFlowsFields() {
        var anyone = new FieldRule.Anyone();
        assertThrows(IllegalArgumentException.class, () -> new CupRules(6, anyone, BracketKind.KNOCKOUT, SeriesFormat.BO1));
        assertThrows(IllegalArgumentException.class, () -> new CupRules(16, anyone, BracketKind.LEAGUE, SeriesFormat.BO1),
                "a league of at most eight");
        assertThrows(IllegalArgumentException.class, () -> new CupRules(4,
                new FieldRule.HandPicked(List.of(character("zyvik"))), BracketKind.KNOCKOUT, SeriesFormat.BO1));
        assertEquals(8, new CupRules(8, anyone, BracketKind.LEAGUE, SeriesFormat.BO3).field());
        assertEquals(6, new CupRules(6, anyone, BracketKind.LEAGUE, SeriesFormat.BO3).field(), "a league of six (ADR 0188)");
        assertThrows(IllegalArgumentException.class, () -> new CupRules(5, anyone, BracketKind.LEAGUE, SeriesFormat.BO1),
                "an even league");
        assertTrue(CupRules.fits(6, BracketKind.LEAGUE));
        assertFalse(CupRules.fits(6, BracketKind.KNOCKOUT));
    }

    @Test
    void theFieldIsDrawnFromItsTiersAndFactionByTheCupsSeed() {
        // given: a Tavern Cup of Nilfgaard's T1–T2
        var rules = new CupRules(4, new FieldRule.ByTier(new TierRange(StrengthTier.T1, StrengthTier.T2),
                Optional.of(Faction.NILFGAARD)), BracketKind.KNOCKOUT, SeriesFormat.BO1);
        // when
        var field = Field.draw(rules, ROSTER, 11);
        // then: three different Characters who fit, the same for the same seed
        assertEquals(3, field.stream().map(CharacterProfile::id).distinct().count());
        for (var character : field) {
            assertEquals(Faction.NILFGAARD, character.faction());
            assertTrue(character.tier().compareTo(StrengthTier.T2) <= 0, character.id());
        }
        assertEquals(field, Field.draw(rules, ROSTER, 11));
        var eight = CupPreset.TAVERN_CUP.rules();
        assertNotEquals(Field.draw(eight, ROSTER, 1), Field.draw(eight, ROSTER, 2), "another seed, another field");
    }

    @Test
    void aFieldTooLargeForItsRuleIsRefusedAndAHandPickedOneKeptAsChosen() {
        var t5 = new CupRules(4, new FieldRule.ByTier(new TierRange(StrengthTier.T5, StrengthTier.T5)),
                BracketKind.KNOCKOUT, SeriesFormat.BO1);
        assertThrows(IllegalArgumentException.class, () -> Field.draw(t5, ROSTER, 1), "nobody is T5");
        var picked = List.of(character("velerad"), character("zyvik"), character("dodger"));
        assertEquals(picked, Field.draw(new CupRules(4, new FieldRule.HandPicked(picked), BracketKind.KNOCKOUT,
                SeriesFormat.BO1), ROSTER, 1));
    }

    @Test
    void theCharactersAreSeededByCalibratedEloAndThePlayerLast() {
        var calibration = new Calibration(Map.of("zyvik", 1250, "dodger", 1250, "velerad", 1700), Map.of(),
                Map.of(), 40, 40);
        var seeded = Field.seeded(List.of(character("dodger"), character("zyvik"), character("velerad")), calibration,
                ROSTER);
        assertEquals(List.of("velerad", "zyvik", "dodger", "player"), seeded.stream().map(Entrant::id).toList(),
                "ties by the roster's order, which has Zyvik before Dodger");
        assertEquals(Entrant.PLAYER, seeded.getLast());
        assertEquals(List.of(character("velerad"), character("zyvik"), character("dodger")), Field.characters(seeded));
    }

    @Test
    void aKnockoutIsTheSmallestThatHoldsEveryone() {
        assertEquals(List.of(4, 8, 16), Field.KNOCKOUTS);
        assertEquals(4, Field.knockout(2));
        assertEquals(4, Field.knockout(4));
        assertEquals(8, Field.knockout(5));
        assertEquals(16, Field.knockout(16));
        assertThrows(IllegalArgumentException.class, () -> Field.knockout(17));
    }

    @Test
    void aGatheredFieldIsSeededByEloTiesInItsOrderAndFilledWithByes() {
        // given: two people and two Characters, a person and a Character at 1300
        var josta = new Entrant.Seated(character("josta"));
        var zyvik = new Entrant.Seated(character("zyvik"));
        var entrants = List.<Entrant>of(new Entrant.Person(0), new Entrant.Person(1), josta, zyvik);
        var elos = Map.<Entrant, Integer>of(new Entrant.Person(0), 1300, new Entrant.Person(1), 900, josta, 1300,
                zyvik, 1500);
        // when / then: the strongest first, the person before the Character on the tie; four fill a knockout
        assertEquals(List.of(zyvik, new Entrant.Person(0), josta, new Entrant.Person(1)),
                Field.gathered(entrants, elos::get, BracketKind.KNOCKOUT));
        // five fill a knockout of eight, the byes last; an odd league rests one a round
        var five = new ArrayList<>(entrants);
        five.add(new Entrant.Person(2));
        var withElo = new HashMap<>(elos);
        withElo.put(new Entrant.Person(2), 1000);
        var knockout = Field.gathered(five, withElo::get, BracketKind.KNOCKOUT);
        assertEquals(8, knockout.size());
        assertEquals(List.of(Entrant.BYE, Entrant.BYE, Entrant.BYE), knockout.subList(5, 8));
        var league = Field.gathered(five, withElo::get, BracketKind.LEAGUE);
        assertEquals(6, league.size());
        assertEquals(Entrant.BYE, league.getLast());
        assertEquals(4, Field.gathered(entrants, elos::get, BracketKind.LEAGUE).size(), "an even league as it is");
    }

    @Test
    void aHostAddsTheNamedThenATiersDrawnFromThoseLeft() {
        var drawn = Field.added(List.of("josta"), List.of(StrengthTier.T2, StrengthTier.T2), ROSTER,
                new SplittableRandom(3));
        assertEquals("josta", drawn.getFirst().id(), "the named first");
        assertEquals(3, drawn.stream().map(CharacterProfile::id).distinct().count());
        assertTrue(drawn.subList(1, 3).stream().allMatch(found -> found.tier() == StrengthTier.T2));
        assertEquals(drawn, Field.added(List.of("josta"), List.of(StrengthTier.T2, StrengthTier.T2), ROSTER,
                new SplittableRandom(3)), "the same seed, the same draw");
        assertThrows(IllegalArgumentException.class, () -> Field.added(List.of("nobody"), List.of(), ROSTER,
                new SplittableRandom(1)));
        assertThrows(IllegalArgumentException.class, () -> Field.added(List.of("josta", "josta"), List.of(), ROSTER,
                new SplittableRandom(1)));
        int t5 = (int) ROSTER.all().stream().filter(found -> found.tier() == StrengthTier.T5).count();
        assertThrows(IllegalArgumentException.class, () -> Field.added(List.of(),
                Collections.nCopies(t5 + 1, StrengthTier.T5), ROSTER, new SplittableRandom(1)),
                "a Tier with none left");
    }
}
