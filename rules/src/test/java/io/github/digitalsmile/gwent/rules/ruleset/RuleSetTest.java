package io.github.digitalsmile.gwent.rules.ruleset;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        assertThrows(IllegalArgumentException.class,
                () -> new RuleSet(3, 2, 9, 10, 10, 3, 3, 2, 2, 1, true, 25, 13, 150, 2, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new RuleSet(2, 3, 0, 10, 10, 3, 3, 2, 2, 1, true, 25, 13, 150, 2, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new RuleSet(2, 3, 9, 10, -1, 3, 3, 2, 2, 1, true, 25, 13, 150, 2, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new RuleSet(2, 3, 9, 10, 10, 3, 3, 2, 2, 1, true, 25, 13, 150, 0, 1, 1));
    }
}
