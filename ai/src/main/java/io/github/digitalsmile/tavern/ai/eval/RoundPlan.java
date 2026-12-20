package io.github.digitalsmile.tavern.ai.eval;

import java.util.Arrays;

/// A deck's Plan as weights by round (game-flow 2.2, ADR 0105): how much a round won and a card kept
/// are worth while that round is played, relative to an even plan.
///
/// @param roundWin a round won, by round (1 to 3)
/// @param cards    a card of hand advantage, by round
public record RoundPlan(double[] roundWin, double[] cards) {

    /// No preference: every round alike.
    public static final RoundPlan EVEN = new RoundPlan(new double[]{1, 1, 1}, new double[]{1, 1, 1});

    public RoundPlan {
        roundWin = roundWin.clone();
        cards = cards.clone();
        if (roundWin.length != 3 || cards.length != 3) {
            throw new IllegalArgumentException("a plan weighs three rounds");
        }
        for (int i = 0; i < 3; i++) {
            if (!(roundWin[i] > 0) || !(cards[i] > 0)) {
                throw new IllegalArgumentException("a plan's weights are positive");
            }
        }
    }

    /// The weight of a round won in `round` (1-based; later rounds as the third).
    public double roundWin(int round) {
        return roundWin[index(round)];
    }

    /// The weight of a card in `round`.
    public double cards(int round) {
        return cards[index(round)];
    }

    private static int index(int round) {
        return Math.clamp(round - 1, 0, 2);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RoundPlan(double[] wins, double[] kept) && Arrays.equals(roundWin, wins)
                && Arrays.equals(cards, kept);
    }

    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(roundWin) + Arrays.hashCode(cards);
    }

    @Override
    public String toString() {
        return "RoundPlan" + Arrays.toString(roundWin) + Arrays.toString(cards);
    }
}
