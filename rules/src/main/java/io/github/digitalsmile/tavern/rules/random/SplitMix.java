package io.github.digitalsmile.tavern.rules.random;

/// SplitMix64 (Steele, Lea and Flood; the generator behind `java.util.SplittableRandom`) as pure
/// functions: its finaliser [#mix(long)], and the value at any position of the stream from a seed
/// [#at(long, long)]. Neighbouring inputs give unrelated outputs, so it turns one seed into the
/// seeds of many independent things (the Matches of a Series, the trials of a deck search).
///
/// Unlike [Pcg32] it holds no state: the value at a position needs no draws before it.
public final class SplitMix {

    /// The stream's step: 2^64 divided by the golden ratio, odd.
    public static final long GAMMA = 0x9E3779B97F4A7C15L;

    private SplitMix() {
    }

    /// SplitMix64's finaliser (`mix64`): a bijection of the 64-bit values that spreads every input bit
    /// over the whole output.
    public static long mix(long value) {
        long z = value;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /// Value `index` (from 0) of the SplitMix64 stream seeded `seed`: `seed` stepped `index + 1` times
    /// by [#GAMMA], then [#mix(long)]ed, as the reference `next()` gives it.
    public static long at(long seed, long index) {
        return mix(seed + (index + 1) * GAMMA);
    }
}
