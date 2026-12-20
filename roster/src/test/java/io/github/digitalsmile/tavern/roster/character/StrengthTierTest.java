package io.github.digitalsmile.tavern.roster.character;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrengthTierTest {

    @Test
    void outsideIsTheDistanceToTheBand() {
        assertEquals(0, StrengthTier.T1.outside(900));
        assertEquals(50, StrengthTier.T1.outside(1050));
        assertEquals(100, StrengthTier.T3.outside(1300));
        assertEquals(12.5, StrengthTier.T2.outside(1087.5));
        assertEquals(0, StrengthTier.T5.outside(2600), "T5's band is open");
        assertEquals(1, StrengthTier.T5.outside(1999));
    }

    @Test
    void aBandHoldsItsEnds() {
        assertTrue(StrengthTier.T2.contains(1100));
        assertTrue(StrengthTier.T2.contains(1300));
        assertFalse(StrengthTier.T2.contains(1300.5));
        assertFalse(StrengthTier.T2.contains(1099));
        assertTrue(StrengthTier.T5.contains(9000), "T5 2000 and up");
        assertFalse(StrengthTier.T5.contains(1999.9));
    }

    @Test
    void aMarginNarrowsTheBandAtEachEndButT5sOpenTop() {
        // T2's band is 1100-1300; 40 in from each end it is 1140-1260
        assertEquals(0, StrengthTier.T2.outside(1140, 40));
        assertEquals(0, StrengthTier.T2.outside(1260, 40));
        assertEquals(20, StrengthTier.T2.outside(1120, 40));
        assertEquals(43, StrengthTier.T2.outside(1303, 40));
        assertEquals(0, StrengthTier.T5.outside(5000, 40));
        assertEquals(10, StrengthTier.T5.outside(2030, 40));
        assertEquals(StrengthTier.T4.outside(1650), StrengthTier.T4.outside(1650, 0));
    }

    @Test
    void aRatingFallsInTheBandBelowWhenBetweenTwo() {
        assertEquals(StrengthTier.T1, StrengthTier.ofRating(500));
        assertEquals(StrengthTier.T1, StrengthTier.ofRating(1050));
        assertEquals(StrengthTier.T2, StrengthTier.ofRating(1100));
        assertEquals(StrengthTier.T5, StrengthTier.ofRating(2500));
    }
}
