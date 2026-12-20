package io.github.digitalsmile.tavern.tournament.series;

import java.util.Objects;
import java.util.function.Function;

/// A value for each of a Series' two entrants: [Side#A]'s, then [Side#B]'s. The wire's Series and Cup views
/// carry their pairs so (ADR 0229).
///
/// @param a A's value
/// @param b B's value
/// @param <T> the values' type
public record Pair<T>(T a, T b) {

    public Pair {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
    }

    /// The pair of `of` A, then `of` B.
    public static <T> Pair<T> of(Function<Side, ? extends T> of) {
        return new Pair<>(of.apply(Side.A), of.apply(Side.B));
    }

    /// `side`'s value.
    public T get(Side side) {
        return side == Side.A ? a : b;
    }
}
