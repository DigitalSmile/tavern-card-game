package io.github.digitalsmile.tavern.profile.record;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RemoteScoreTest {

    @Test
    void equalRatingsPayTheBase() {
        var score = new RemoteScore(1200, 1200, Result.WIN_2_1, 30);
        assertEquals(0.5, score.expected(), 1e-9);
        assertEquals(1.0, score.factor(), 1e-9);
        assertEquals(100 + 30, score.points());
    }

    @Test
    void anUnderdogsWinPaysMoreAndAFavouritesLess() {
        // 200 points apart: p = 1 / (1 + √10) for the underdog
        double p = 1 / (1 + Math.sqrt(10));
        var underdog = new RemoteScore(1000, 1200, Result.WIN_2_0, 0);
        assertEquals(2 * (1 - p), underdog.factor(), 1e-9);
        assertEquals(Math.round(100 * 2 * (1 - p) * 1.25), underdog.points());
        var favourite = new RemoteScore(1200, 1000, Result.WIN_2_0, 0);
        assertEquals(2 * p, favourite.factor(), 1e-9);
    }

    @Test
    void theFactorIsClamped() {
        assertEquals(RemoteScore.MAX_FACTOR, new RemoteScore(0, 3000, Result.DRAW, 0).factor());
        assertEquals(RemoteScore.MIN_FACTOR, new RemoteScore(3000, 0, Result.DRAW, 0).factor());
    }

    @Test
    void aLossBooksNoMargin() {
        assertEquals(20, new RemoteScore(1200, 1200, Result.LOSS_1_2, 40).points());
        assertEquals(0, new RemoteScore(1200, 1200, Result.LOSS_0_2, 40).points());
        assertEquals(100 + Score.MARGIN_CAP, new RemoteScore(1200, 1200, Result.WIN_2_1, 80).points());
        assertThrows(IllegalArgumentException.class, () -> new RemoteScore(1, 1, Result.DRAW, -1));
    }

    @Test
    void aDeclinedStakeHalvesTheBaseButNotTheMargin() {
        assertEquals(50 + 30, new RemoteScore(1200, 1200, Result.WIN_2_1, true, 30).points());
        assertEquals(new RemoteScore(1200, 1200, Result.WIN_2_1, 30),
                new RemoteScore(1200, 1200, Result.WIN_2_1, false, 30));
    }
}
