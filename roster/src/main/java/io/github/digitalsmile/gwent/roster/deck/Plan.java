package io.github.digitalsmile.gwent.roster.deck;

import io.github.digitalsmile.gwent.ai.eval.RoundPlan;

import java.util.Arrays;
import java.util.Locale;

/// A deck's preferred Round strategy (game-flow 2.2): what a Character playing it aims for. The search
/// reads it as weights by round on a round won and a card kept ([#roundPlan], ADR 0105).
public enum Plan {
    /// Win Round 1 at almost any cost, then bleed.
    R1_ALL_IN,
    /// Win Round 1 efficiently, bleed Round 2 to a set depth.
    R1_TEMPO_BLEED,
    /// Contest Round 1 with low-value cards, pass early in Round 2, play a long Round 3.
    R1_CHEAP_LONG_R3,
    /// Give up a Round to stay ahead on cards, win 2–1.
    CARDS_FIRST,
    /// No preferred Plan; the search decides.
    ADAPTIVE;

    /// The Plan as the search's round weights: a round won and a card kept in Round 1 and 2.
    ///
    /// | Plan | Round 1 win | Card in Round 1 | Card in Round 2 |
    /// |---|---|---|---|
    /// | `r1-all-in` | × 1.5 | × 0.6 | × 1 |
    /// | `r1-tempo-bleed` | × 1.25 | × 0.85 | × 1.1 |
    /// | `r1-cheap-long-r3` | × 0.8 | × 1.25 | × 1.2 |
    /// | `cards-first` | × 0.6 | × 1.5 | × 1.2 |
    /// | `adaptive` | even | even | even |
    public RoundPlan roundPlan() {
        return switch (this) {
            case R1_ALL_IN -> new RoundPlan(new double[]{1.5, 1, 1}, new double[]{0.6, 1, 1});
            case R1_TEMPO_BLEED -> new RoundPlan(new double[]{1.25, 1, 1}, new double[]{0.85, 1.1, 1});
            case R1_CHEAP_LONG_R3 -> new RoundPlan(new double[]{0.8, 1, 1}, new double[]{1.25, 1.2, 1});
            case CARDS_FIRST -> new RoundPlan(new double[]{0.6, 1, 1}, new double[]{1.5, 1.2, 1});
            case ADAPTIVE -> RoundPlan.EVEN;
        };
    }

    /// Game-flow's word: `r1-all-in`, `cards-first`.
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Plan parse(String word) {
        return Arrays.stream(values()).filter(plan -> plan.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Plan " + word));
    }
}
