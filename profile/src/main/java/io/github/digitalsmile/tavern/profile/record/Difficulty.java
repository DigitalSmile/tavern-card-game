package io.github.digitalsmile.tavern.profile.record;

import java.util.Arrays;
import java.util.Locale;

/// The global difficulty (game-flow 2.3): it scales every Character's iterations (Story × 0.25,
/// Normal × 1, Hard × 4; the Profiles stay as they are, ADR 0106) and Score's `D` (4.1).
public enum Difficulty {
    STORY(0.5, 0.25),
    NORMAL(1.0, 1),
    HARD(1.5, 4);

    private final double scoreFactor;
    private final double iterations;

    Difficulty(double scoreFactor, double iterations) {
        this.scoreFactor = scoreFactor;
        this.iterations = iterations;
    }

    /// Score's `D`.
    public double scoreFactor() {
        return scoreFactor;
    }

    /// The factor on every Character's iterations.
    public double iterations() {
        return iterations;
    }

    /// `story`, `normal`, `hard`.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Difficulty parse(String word) {
        return Arrays.stream(values()).filter(value -> value.word().equals(word.strip().toLowerCase(Locale.ROOT)))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("no difficulty " + word));
    }
}
