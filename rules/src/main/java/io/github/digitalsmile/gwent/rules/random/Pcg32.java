package io.github.digitalsmile.gwent.rules.random;

/// PCG32 (PCG-XSH-RR, 64-bit state, 32-bit output) after O'Neill's reference `pcg32_random_r`.
///
/// The match PRNG: a match is fully defined by seed + decks + action list (plan section 4.1),
/// so all randomness of the rules (coin flip, shuffles, mulligan reinsertion) draws from one
/// instance held by the game state. Unlike `java.util.Random` the whole state is two longs,
/// so it is copied with the game state and hashed into the state hash.
///
/// Not thread-safe; every copy is independent.
public final class Pcg32 {

    private static final long MULTIPLIER = 6364136223846793005L;

    /// Stream used by [#seeded(long)]; any value works, it only selects one of 2^63 sequences.
    public static final long DEFAULT_STREAM = 0x4777656e74L;

    private long state;
    private final long increment;

    private Pcg32(long state, long increment) {
        this.state = state;
        this.increment = increment;
    }

    /// Seeds a generator like the reference `pcg32_srandom_r(seed, stream)`.
    public static Pcg32 seeded(long seed, long stream) {
        var rng = new Pcg32(0L, (stream << 1) | 1L);
        rng.nextInt();
        rng.state += seed;
        rng.nextInt();
        return rng;
    }

    /// Seeds a generator on [#DEFAULT_STREAM].
    public static Pcg32 seeded(long seed) {
        return seeded(seed, DEFAULT_STREAM);
    }

    /// Recreates a generator from the values of [#state()] and [#increment()].
    public static Pcg32 restore(long state, long increment) {
        if ((increment & 1L) == 0) {
            throw new IllegalArgumentException("increment must be odd");
        }
        return new Pcg32(state, increment);
    }

    /// An independent generator in the same state.
    public Pcg32 copy() {
        return new Pcg32(state, increment);
    }

    /// Current 64-bit state.
    public long state() {
        return state;
    }

    /// Odd stream increment.
    public long increment() {
        return increment;
    }

    /// Next uniformly distributed 32-bit value.
    public int nextInt() {
        long old = state;
        state = old * MULTIPLIER + increment;
        int xorShifted = (int) (((old >>> 18) ^ old) >>> 27);
        int rotation = (int) (old >>> 59);
        return Integer.rotateRight(xorShifted, rotation);
    }

    /// Uniform value in `[0, bound)` without modulo bias (reference `pcg32_boundedrand_r`).
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive: " + bound);
        }
        int threshold = Integer.remainderUnsigned(-bound, bound);
        while (true) {
            int r = nextInt();
            if (Integer.compareUnsigned(r, threshold) >= 0) {
                return Integer.remainderUnsigned(r, bound);
            }
        }
    }

    /// Next 64-bit value from two outputs.
    public long nextLong() {
        long high = nextInt() & 0xffff_ffffL;
        long low = nextInt() & 0xffff_ffffL;
        return (high << 32) | low;
    }

    /// Uniform value in `[0, 1)` with 53 random bits.
    public double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    /// Fair coin.
    public boolean nextBoolean() {
        return nextInt() < 0;
    }

    /// Fisher–Yates shuffle of `values[from, to)`.
    public void shuffle(int[] values, int from, int to) {
        for (int i = to - 1; i > from; i--) {
            int j = from + nextInt(i - from + 1);
            int tmp = values[i];
            values[i] = values[j];
            values[j] = tmp;
        }
    }
}
