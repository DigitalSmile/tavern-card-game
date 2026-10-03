package io.github.digitalsmile.gwent.tools.probe.analysis;

import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;

/// Minimum, median, maximum and sum of a set of whole numbers (bytes, milliseconds).
public record Stats(int count, long min, long median, long max, long sum) {

    /// Empty when `values` is.
    public static Optional<Stats> of(Collection<Long> values) {
        if (values.isEmpty()) {
            return Optional.empty();
        }
        var sorted = values.stream().mapToLong(Long::longValue).sorted().toArray();
        return Optional.of(new Stats(sorted.length, sorted[0], median(sorted), sorted[sorted.length - 1],
                Arrays.stream(sorted).sum()));
    }

    /// Lower median for an even count, so the result is always one of the values.
    private static long median(long[] sorted) {
        return sorted[(sorted.length - 1) / 2];
    }
}
