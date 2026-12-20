package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The Provision allowance's numbers (game-flow 4.4, ADR 0183).
class AllowanceRulesTest {

    private static final AllowanceRules RULES = AllowanceRules.standard(RuleSet.STANDARD);

    @Test
    void everyoneStartsAtGameFlowsNumbersFromS() {
        assertEquals(130, RULES.person());
        assertEquals(130, RULES.start(StrengthTier.T1, 999));
        assertEquals(138, RULES.start(StrengthTier.T2, 999));
        assertEquals(145, RULES.start(StrengthTier.T3, 999));
        assertEquals(150, RULES.start(StrengthTier.T4, 999));
        assertEquals(142, RULES.start(StrengthTier.T5, 142), "a T5 starts at the player's");
    }

    @Test
    void itGrowsByTwoASeriesAndFourACupUpToTheCeilingAndNeverFalls() {
        assertEquals(130, RULES.grown(130, 0, false));
        assertEquals(136, RULES.grown(130, 3, false));
        assertEquals(140, RULES.grown(130, 3, true));
        assertEquals(160, RULES.grown(156, 3, true), "the ceiling is S + 10");
        assertEquals(163, RULES.grown(163, 1, false), "above the ceiling it stays");
    }

    @Test
    void everyCharacterTierBelowT5NeedsItsStart() {
        assertThrows(IllegalArgumentException.class, () -> new AllowanceRules(130, Map.of(StrengthTier.T1, 130), 2, 4,
                160));
        assertThrows(IllegalArgumentException.class, () -> new AllowanceRules(130, RULES.characters(), -2, 4, 160));
    }
}
