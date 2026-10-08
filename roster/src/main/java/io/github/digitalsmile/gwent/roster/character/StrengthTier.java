package io.github.digitalsmile.gwent.roster.character;

import java.util.Arrays;

/// A Character's strength band (game-flow 2.3): T1 Tavern to T5 Collector. Calibration (M10) assigns
/// it from measured Elo; until then it is the Profile's. Not the AI's `Tier`, which names the kind of
/// agent.
public enum StrengthTier {
    /// Tavern.
    T1(1.0, 800, 1000),
    /// Local champion.
    T2(1.5, 1100, 1300),
    /// High stakes.
    T3(2.25, 1400, 1600),
    /// Master.
    T4(3.5, 1700, 1900),
    /// Collector: the grand master.
    T5(5.0, 2000, 2200);

    private final double scoreFactor;
    private final int low;
    private final int high;

    StrengthTier(double scoreFactor, int low, int high) {
        this.scoreFactor = scoreFactor;
        this.low = low;
        this.high = high;
    }

    /// 1 to 5.
    public int number() {
        return ordinal() + 1;
    }

    /// Score's `T` against a Character of this Tier (game-flow 4.1).
    public double scoreFactor() {
        return scoreFactor;
    }

    /// The lowest Elo of the band (game-flow 2.5).
    public int low() {
        return low;
    }

    /// The highest Elo of the band; T5's is open, and this is where its middle is taken from.
    public int high() {
        return high;
    }

    /// The Elo a Character of this Tier stands for until M10 calibrates it: the band's middle.
    public int placeholderElo() {
        return (low + high) / 2;
    }

    /// The rating band of `rating` (game-flow glossary): the Tier whose band contains it, or the band
    /// below when it falls between two; T1 below them all.
    public static StrengthTier ofRating(int rating) {
        var values = values();
        for (int i = values.length - 1; i > 0; i--) {
            if (rating >= values[i].low) {
                return values[i];
            }
        }
        return T1;
    }

    /// `T1` … `T5`.
    public static StrengthTier parse(String word) {
        return Arrays.stream(values()).filter(tier -> tier.name().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Tier " + word));
    }
}
