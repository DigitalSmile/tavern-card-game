package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BandsTest {

    @Test
    void outsideIsTheDistanceToTheBand() {
        assertEquals(0, Bands.outside(900, StrengthTier.T1));
        assertEquals(50, Bands.outside(1050, StrengthTier.T1));
        assertEquals(100, Bands.outside(1300, StrengthTier.T3));
        assertEquals(0, Bands.outside(2600, StrengthTier.T5), "T5's band is open");
    }

    @Test
    void theShiftPutsTheRatingsOnGameFlowsScale() {
        // a T1 at -450 and a T3 at +150 fit their bands with any shift from 1250 to 1450: the middle
        assertEquals(1350, Bands.shift(new double[]{-450, 150}, List.of(StrengthTier.T1, StrengthTier.T3)));
        // a T1 above a T2 cannot both fit: the shift leaves the least outside
        double shift = Bands.shift(new double[]{100, -100}, List.of(StrengthTier.T1, StrengthTier.T2));
        assertEquals(300, Bands.outside(100 + shift, StrengthTier.T1) + Bands.outside(-100 + shift, StrengthTier.T2), 1);
    }

    @Test
    void theLadderRisesAndMovesByItsElo() {
        for (int i = 1; i < Ladder.RUNGS.size(); i++) {
            assertTrue(Ladder.elo(i) > Ladder.elo(i - 1), "rung " + i);
        }
        int top = Ladder.RUNGS.size() - 1;
        assertEquals(0, Ladder.clamp(-3));
        assertEquals(top, Ladder.clamp(99));
        assertEquals(1, Ladder.rung(0).blunder(), "the lowest rung blunders at every decision");
        assertEquals(0, Ladder.rung(top).slip());
        assertEquals(0, Ladder.rung(top).blunder());
        // a gain moves to the rung nearest it, at least one rung, never off the ladder
        assertEquals(top, Ladder.toward(top, 500));
        assertEquals(0, Ladder.toward(3, -5_000));
        assertEquals(5, Ladder.toward(4, 1));
        assertEquals(4, Ladder.toward(4, 0));
        int level = Ladder.toward(top, -300);
        assertTrue(Math.abs(Ladder.elo(level) - (Ladder.elo(top) - 300)) <= 40, "rung " + level);
    }

    @Test
    void aCardRatesByTheScoreWhenItWasPlayed() {
        // the deck scored 50 of 100; with the card played, 30 of 40
        var ratings = CalibrationMain.ratings(Map.of(0, new int[]{100, 100}, 7, new int[]{40, 60}));
        assertTrue(ratings.get(7) > 150 && ratings.get(7) < 200, String.valueOf(ratings.get(7)));
        assertEquals(1, ratings.size(), "the deck's own line is not a card");
    }
}
