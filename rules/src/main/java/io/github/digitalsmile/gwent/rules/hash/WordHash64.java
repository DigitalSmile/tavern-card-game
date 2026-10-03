package io.github.digitalsmile.gwent.rules.hash;

/// Fast 64-bit hash for in-memory keys. Each value is mixed with its position on its own and the
/// results are summed, so the multiplications don't wait for each other (FNV-1a needs four
/// dependent multiplications per int); a SplitMix64 finalizer spreads the sum.
///
/// Order-sensitive (the position goes into every term) and well spread, but **not stable**: the
/// constants may change between versions, so its values must never be stored or compared across
/// runs. Use [Fnv1a64] for that.
public final class WordHash64 implements Hash64 {

    private static final long POSITION = 0x9e3779b97f4a7c15L;
    private static final long MULTIPLIER = 0xbf58476d1ce4e5b9L;

    private long sum;
    private long position;

    @Override
    public WordHash64 putByte(int value) {
        return putLong(value & 0xff);
    }

    @Override
    public WordHash64 putInt(int value) {
        return putLong(value);
    }

    @Override
    public WordHash64 putLong(long value) {
        long term = (value ^ position) * MULTIPLIER;
        sum += term ^ (term >>> 29);
        position += POSITION;
        return this;
    }

    @Override
    public WordHash64 putBoolean(boolean value) {
        return putLong(value ? 1 : 0);
    }

    @Override
    public WordHash64 putInts(int[] values, int count) {
        long s = sum;
        long p = position;
        for (int i = 0; i < count; i++) {
            long term = (values[i] ^ p) * MULTIPLIER;
            s += term ^ (term >>> 29);
            p += POSITION;
        }
        sum = s;
        position = p;
        return this;
    }

    @Override
    public WordHash64 putBytes(byte[] values, int count) {
        long s = sum;
        long p = position;
        for (int i = 0; i < count; i++) {
            long term = ((values[i] & 0xff) ^ p) * MULTIPLIER;
            s += term ^ (term >>> 29);
            p += POSITION;
        }
        sum = s;
        position = p;
        return this;
    }

    @Override
    public WordHash64 putBooleans(boolean[] values, int count) {
        long s = sum;
        long p = position;
        for (int i = 0; i < count; i++) {
            long term = ((values[i] ? 1 : 0) ^ p) * MULTIPLIER;
            s += term ^ (term >>> 29);
            p += POSITION;
        }
        sum = s;
        position = p;
        return this;
    }

    @Override
    public long value() {
        long z = sum ^ position;
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }
}
