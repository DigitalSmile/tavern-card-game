package io.github.digitalsmile.tavern.render.particle;

import java.util.random.RandomGenerator;

/// A value an emitter draws for each particle, uniformly between `min` and `max` (ADR 0061).
///
/// @param min the least value
/// @param max the greatest, at least `min`
public record Range(float min, float max) {

    public Range {
        if (!(min <= max) || !Float.isFinite(min) || !Float.isFinite(max)) {
            throw new IllegalArgumentException("a range from " + min + " to " + max);
        }
    }

    /// Always `value`.
    public static Range of(float value) {
        return new Range(value, value);
    }

    /// From `min` to `max`.
    public static Range of(float min, float max) {
        return new Range(min, max);
    }

    /// A value drawn from `random`.
    public float sample(RandomGenerator random) {
        return min == max ? min : min + random.nextFloat() * (max - min);
    }
}
