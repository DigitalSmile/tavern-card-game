package io.github.digitalsmile.tavern.rules.ruleset;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleSetTest {

    private final RuleSet rules = RuleSet.STANDARD;

    @Test
    void standardMatchesPlanSection3() {
        assertEquals(2, rules.roundsToWin());
        assertEquals(3, rules.maxRounds());
        assertEquals(9, rules.rowLimit());
        assertEquals(10, rules.handLimit());
        assertEquals(10, rules.initialDraw());
        assertEquals(3, rules.roundDraw());
        assertTrue(rules.tieGivesBothRoundWin());
        assertEquals(25, rules.minDeckSize());
        assertEquals(13, rules.minUnits());
        assertEquals(150, rules.baseProvisions());
        assertEquals(1, rules.stratagemsPerDeck());
    }

    @Test
    void copyLimitsFollowColor() {
        assertEquals(2, rules.maxCopies(CardColor.BRONZE));
        assertEquals(1, rules.maxCopies(CardColor.GOLD));
        assertEquals(1, rules.maxCopies(CardColor.LEADER));
    }

    @Test
    void roundOneMulligansDependOnCoinFlip() {
        assertEquals(3, rules.mulligans(1, true, 0));
        assertEquals(2, rules.mulligans(1, false, 0));
    }

    @Test
    void laterRoundsGainOneMulliganPerSkippedDraw() {
        assertEquals(2, rules.mulligans(2, true, 0));
        assertEquals(2, rules.mulligans(3, false, 0));
        assertEquals(4, rules.mulligans(2, false, 2));
    }

    @Test
    void rejectsInconsistentValues() {
        assertThrows(IllegalArgumentException.class, () -> RuleSet.STANDARD.withRoundsToWin(3).withMaxRounds(2));
        assertThrows(IllegalArgumentException.class, () -> RuleSet.STANDARD.withRowLimit(0));
        assertThrows(IllegalArgumentException.class, () -> RuleSet.STANDARD.withInitialDraw(-1));
        assertThrows(IllegalArgumentException.class, () -> RuleSet.STANDARD.withMaxBronzeCopies(0));
    }

    @Test
    void variantsAreOffInTheStandardRulesAndAddUp() {
        for (var variant : RuleVariant.values()) {
            assertFalse(RuleSet.STANDARD.has(variant), variant::name);
        }
        var rules = RuleSet.STANDARD.with(RuleVariant.RANDOM_TIES).with(RuleVariant.HALVES_ROUND_UP, RuleVariant.RANDOM_TIES);
        assertEquals(Set.of(RuleVariant.RANDOM_TIES, RuleVariant.HALVES_ROUND_UP), rules.variants());
        assertTrue(rules.has(RuleVariant.HALVES_ROUND_UP));
        assertEquals(RuleSet.STANDARD.handLimit(), rules.handLimit(), "every constant is kept");
        assertEquals(rules, RuleSet.STANDARD.with(RuleVariant.HALVES_ROUND_UP, RuleVariant.RANDOM_TIES), "a value");
    }

    @Test
    void eachWitherReplacesItsOwnComponent() {
        // when
        var changed = RuleSet.STANDARD.withRoundsToWin(3).withMaxRounds(5).withRowLimit(8).withHandLimit(11)
                .withInitialDraw(9).withRoundDraw(2).withFirstPlayerMulligansRound1(4)
                .withSecondPlayerMulligansRound1(3).withLaterRoundMulligans(1).withExtraMulligansPerSkippedDraw(0)
                .withTieGivesBothRoundWin(false).withMinDeckSize(24).withMinUnits(12).withBaseProvisions(160)
                .withMaxBronzeCopies(3).withMaxGoldCopies(2).withStratagemsPerDeck(0)
                .withVariants(Set.of(RuleVariant.RANDOM_TIES));
        // then
        assertEquals(new RuleSet(3, 5, 8, 11, 9, 2, 4, 3, 1, 0, false, 24, 12, 160, 3, 2, 0,
                Set.of(RuleVariant.RANDOM_TIES)), changed);
        assertEquals(RuleSet.STANDARD, RuleSet.STANDARD.withHandLimit(10), "the same value is the same ruleset");
        assertEquals(RuleSet.STANDARD, changed.withVariants(Set.of()).withRoundsToWin(2).withMaxRounds(3)
                .withRowLimit(9).withHandLimit(10).withInitialDraw(10).withRoundDraw(3)
                .withFirstPlayerMulligansRound1(3).withSecondPlayerMulligansRound1(2).withLaterRoundMulligans(2)
                .withExtraMulligansPerSkippedDraw(1).withTieGivesBothRoundWin(true).withMinDeckSize(25)
                .withMinUnits(13).withBaseProvisions(150).withMaxBronzeCopies(2).withMaxGoldCopies(1)
                .withStratagemsPerDeck(1));
        assertThrows(IllegalArgumentException.class, () -> RuleSet.STANDARD.withMaxRounds(1),
                "a wither's result is checked");
    }

    @Test
    void variantListsParseFromTheCommandLine() {
        assertEquals(Set.of(), RuleVariant.parseList("none"));
        assertEquals(Set.of(RuleVariant.values()), RuleVariant.parseList("all"));
        assertEquals(Set.of(RuleVariant.RANDOM_TIES, RuleVariant.PASSED_PLAYER_TURNS),
                RuleVariant.parseList("random-ties, Passed-Player-Turns"));
        assertThrows(IllegalArgumentException.class, () -> RuleVariant.parseList("random-ties,nope"));
    }
}
