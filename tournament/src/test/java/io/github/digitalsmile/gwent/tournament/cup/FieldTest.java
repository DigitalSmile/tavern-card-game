package io.github.digitalsmile.gwent.tournament.cup;

import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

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
    }
}
