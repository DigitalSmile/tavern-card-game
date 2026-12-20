package io.github.digitalsmile.tavern.ai.tree;

/// A Character's appetite for variance at one decision (ADR 0105), `-1` to `1`: how the search's
/// [RootChoice] weighs a root action's spread of values against its mean. Without risk (`0`) the most
/// visited action is taken; with it, the best `Q + WEIGHT · risk · spread` among the actions within half
/// of the most visits, so a bold Character (`risk > 0`) prefers lines that vary and a cautious one
/// (`risk < 0`) lines that do not.
///
/// @param value the appetite, `-1` to `1`
record Risk(double value) {

    /// How much a unit of risk weighs a root action's spread of values.
    static final double WEIGHT = 0.5;

    /// @throws IllegalArgumentException when `value` is not in `[-1, 1]` (or is NaN)
    Risk {
        if (!(value >= -1 && value <= 1)) {
            throw new IllegalArgumentException("risk must be in [-1, 1]: " + value);
        }
    }

    /// Whether a root action of `visits` is in the running against the most visited one's `most`: only
    /// the most visited without risk, those within half of it with.
    boolean considers(int visits, int most) {
        return value == 0 ? visits >= most : 2 * visits >= most;
    }

    /// The score of a root action of mean `mean` whose node is `node`: its mean without risk, else
    /// `mean + WEIGHT · risk · spread`.
    double score(double mean, Node node) {
        return value == 0 ? mean : mean + WEIGHT * value * node.spread();
    }
}
