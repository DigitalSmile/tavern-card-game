package io.github.digitalsmile.gwent.profile.record;

/// The global difficulty (game-flow 2.3): it scales the search's iterations (M10) and Score's `D`
/// (4.1). Normal until the setting arrives.
public enum Difficulty {
    STORY(0.5),
    NORMAL(1.0),
    HARD(1.5);

    private final double scoreFactor;

    Difficulty(double scoreFactor) {
        this.scoreFactor = scoreFactor;
    }

    /// Score's `D`.
    public double scoreFactor() {
        return scoreFactor;
    }
}
