package io.github.digitalsmile.tavern.roster.dossier;

import java.util.OptionalDouble;

/// Observations of one number, kept as their count and sum.
///
/// @param count how many were seen
/// @param sum   their sum
public record Tally(int count, long sum) {

    /// Nothing seen.
    public static final Tally EMPTY = new Tally(0, 0);

    public Tally {
        if (count < 0) {
            throw new IllegalArgumentException("a negative count: " + count);
        }
    }

    /// This tally with `value` seen once more.
    public Tally add(int value) {
        return new Tally(count + 1, sum + value);
    }

    /// The mean, once anything was seen.
    public OptionalDouble mean() {
        return count == 0 ? OptionalDouble.empty() : OptionalDouble.of((double) sum / count);
    }
}
