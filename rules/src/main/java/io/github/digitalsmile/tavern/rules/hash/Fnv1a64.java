package io.github.digitalsmile.tavern.rules.hash;

import java.util.HexFormat;

/// Incremental 64-bit FNV-1a hash.
///
/// Used for the stable game state hash (plan section 10: golden replays). Values are fed
/// byte by byte in little-endian order, so the result depends only on the sequence of values
/// put, never on identity hash codes, `hashCode()` implementations or collection iteration order.
public final class Fnv1a64 implements Hash64 {

    /// FNV-1a 64-bit offset basis.
    private static final long OFFSET_BASIS = 0xcbf29ce484222325L;
    private static final long PRIME = 0x100000001b3L;

    private long hash = OFFSET_BASIS;

    /// Mixes in the low 8 bits of `value`.
    @Override
    public Fnv1a64 putByte(int value) {
        hash ^= value & 0xff;
        hash *= PRIME;
        return this;
    }

    /// Mixes in four bytes, little-endian.
    @Override
    public Fnv1a64 putInt(int value) {
        for (int shift = 0; shift < 32; shift += 8) {
            putByte(value >>> shift);
        }
        return this;
    }

    /// Mixes in eight bytes, little-endian.
    @Override
    public Fnv1a64 putLong(long value) {
        putInt((int) value);
        return putInt((int) (value >>> 32));
    }

    /// Mixes in one byte: 1 for true, 0 for false.
    @Override
    public Fnv1a64 putBoolean(boolean value) {
        return putByte(value ? 1 : 0);
    }

    /// Current hash value.
    @Override
    public Fnv1a64 putInts(int[] values, int count) {
        long h = hash;
        for (int i = 0; i < count; i++) {
            int value = values[i];
            for (int shift = 0; shift < 32; shift += 8) {
                h = (h ^ ((value >>> shift) & 0xff)) * PRIME;
            }
        }
        hash = h;
        return this;
    }

    @Override
    public Fnv1a64 putBytes(byte[] values, int count) {
        long h = hash;
        for (int i = 0; i < count; i++) {
            h = (h ^ (values[i] & 0xff)) * PRIME;
        }
        hash = h;
        return this;
    }

    @Override
    public Fnv1a64 putBooleans(boolean[] values, int count) {
        long h = hash;
        for (int i = 0; i < count; i++) {
            h = (h ^ (values[i] ? 1 : 0)) * PRIME;
        }
        hash = h;
        return this;
    }

    @Override
    public long value() {
        return hash;
    }

    /// Formats a hash as 16 lowercase hex digits.
    public static String hex(long hash) {
        return HexFormat.of().toHexDigits(hash);
    }
}
