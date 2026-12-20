package io.github.digitalsmile.tavern.sim.calibrate;

import java.util.Arrays;

/// Elo ratings by maximum likelihood from a round-robin (game-flow 2.5, ADR 0107): the Bradley–Terry
/// model, `P(i beats j) = 1 / (1 + 10^((r_j − r_i) / 400))`, with a draw as half a win each, fitted by
/// the minorization–maximization iteration. The ratings average 0; only differences mean anything.
public final class EloFit {

    /// Iterations of the fit; it converges well before.
    static final int ITERATIONS = 2_000;

    private EloFit() {
    }

    /// The ratings of `tally`'s entrants, in its order, averaging 0.
    public static double[] fit(Tally tally) {
        int n = tally.names().size();
        double[] strength = new double[n];
        Arrays.fill(strength, 1);
        for (int round = 0; round < ITERATIONS; round++) {
            double[] next = new double[n];
            for (int i = 0; i < n; i++) {
                // half a point of prior against an average entrant keeps a perfect score finite
                double won = tally.points(i) + 0.5;
                double expected = 1 / (strength[i] + 1);
                for (int j = 0; j < n; j++) {
                    if (j != i && tally.games()[i][j] > 0) {
                        expected += tally.games()[i][j] / (strength[i] + strength[j]);
                    }
                }
                next[i] = won / expected;
            }
            double logMean = 0;
            for (double value : next) {
                logMean += Math.log(value) / n;
            }
            for (int i = 0; i < n; i++) {
                strength[i] = next[i] / Math.exp(logMean);
            }
        }
        double[] elo = new double[n];
        for (int i = 0; i < n; i++) {
            elo[i] = 400 * Math.log10(strength[i]);
        }
        return elo;
    }
}
