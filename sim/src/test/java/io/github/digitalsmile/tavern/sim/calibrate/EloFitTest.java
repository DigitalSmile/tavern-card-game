package io.github.digitalsmile.tavern.sim.calibrate;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EloFitTest {

    /// A tally of three where `a` takes `ab` of 100 from `b`, `bc` of 100 from `c`, `ac` of 100 from `c`.
    private static Tally tally(double ab, double bc, double ac) {
        var tally = Tally.empty(List.of("a", "b", "c"));
        set(tally, 0, 1, ab);
        set(tally, 1, 2, bc);
        set(tally, 0, 2, ac);
        return tally;
    }

    private static void set(Tally tally, int i, int j, double points) {
        tally.games()[i][j] = tally.games()[j][i] = 100;
        tally.points()[i][j] = points;
        tally.points()[j][i] = 100 - points;
    }

    @Test
    void evenResultsAreEvenRatings() {
        var elo = EloFit.fit(tally(50, 50, 50));
        for (double value : elo) {
            assertEquals(0, value, 1e-6);
        }
    }

    @Test
    void theRatingsReproduceTheScores() {
        // 76 % is about 200 Elo, and Elo adds up: a 200 over b, b 200 over c, a 400 over c
        var elo = EloFit.fit(tally(76, 76, 91));
        assertEquals(0, elo[0] + elo[1] + elo[2], 1e-6, "they average 0");
        assertEquals(200, elo[0] - elo[1], 25);
        assertEquals(200, elo[1] - elo[2], 25);
        assertTrue(elo[0] > elo[1] && elo[1] > elo[2]);
    }

    @Test
    void aPerfectScoreStaysFinite() {
        var elo = EloFit.fit(tally(100, 100, 100));
        assertTrue(Double.isFinite(elo[0]) && elo[0] > 500, String.valueOf(elo[0]));
    }
}
