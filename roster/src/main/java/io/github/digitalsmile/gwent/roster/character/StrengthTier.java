package io.github.digitalsmile.gwent.roster.character;

import java.util.Arrays;

/// A Character's strength band (game-flow 2.3): T1 Tavern to T5 Collector. Calibration (M10) assigns
/// it from measured Elo; until then it is the Profile's. Not the AI's `Tier`, which names the kind of
/// agent.
public enum StrengthTier {
    /// Tavern.
    T1,
    /// Local champion.
    T2,
    /// High stakes.
    T3,
    /// Master.
    T4,
    /// Collector: the grand master.
    T5;

    /// 1 to 5.
    public int number() {
        return ordinal() + 1;
    }

    /// `T1` … `T5`.
    public static StrengthTier parse(String word) {
        return Arrays.stream(values()).filter(tier -> tier.name().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Tier " + word));
    }
}
