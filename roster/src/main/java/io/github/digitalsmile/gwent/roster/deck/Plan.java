package io.github.digitalsmile.gwent.roster.deck;

import java.util.Arrays;
import java.util.Locale;

/// A deck's preferred Round strategy (game-flow 2.2): what a Character playing it aims for. The search
/// of M10 reads it; until then it is data (ADR 0098).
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

    /// Game-flow's word: `r1-all-in`, `cards-first`.
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Plan parse(String word) {
        return Arrays.stream(values()).filter(plan -> plan.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Plan " + word));
    }
}
