package io.github.digitalsmile.tavern.rules.hash;

/// A 64-bit hash fed value by value. [Fnv1a64] is the stable one (replays, golden hashes);
/// [WordHash64] is a faster one for in-memory keys such as the AI's transposition table.
public sealed interface Hash64 permits Fnv1a64, WordHash64 {

    /// Mixes in the low 8 bits of `value`.
    Hash64 putByte(int value);

    Hash64 putInt(int value);

    Hash64 putLong(long value);

    /// Mixes in 1 for true, 0 for false.
    Hash64 putBoolean(boolean value);

    /// Mixes in `values[0, count)` as ints, in order; same result as one [#putInt] per value.
    Hash64 putInts(int[] values, int count);

    /// Mixes in `values[0, count)` as bytes, in order; same result as one [#putByte] per value.
    Hash64 putBytes(byte[] values, int count);

    /// Mixes in `values[0, count)`, in order; same result as one [#putBoolean] per value.
    Hash64 putBooleans(boolean[] values, int count);

    /// Current hash value.
    long value();
}
