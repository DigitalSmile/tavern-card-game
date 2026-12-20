package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.hash.Hash64;

import java.util.Arrays;

/// Growable list of primitive ints: the storage of one zone, mulligan blacklist or history.
/// Index 0 is the first element; for a deck the last element is the top card.
final class IntList {

    private int[] data;
    private int size;

    IntList(int capacity) {
        data = new int[Math.max(capacity, 4)];
    }

    IntList(IntList other) {
        data = Arrays.copyOf(other.data, Math.max(other.size, 4));
        size = other.size;
    }

    int size() {
        return size;
    }

    int get(int index) {
        checkIndex(index, size);
        return data[index];
    }

    void set(int index, int value) {
        checkIndex(index, size);
        data[index] = value;
    }

    void add(int value) {
        insert(size, value);
    }

    void insert(int index, int value) {
        checkIndex(index, size + 1);
        if (size == data.length) {
            data = Arrays.copyOf(data, data.length * 2);
        }
        System.arraycopy(data, index, data, index + 1, size - index);
        data[index] = value;
        size++;
    }

    int removeAt(int index) {
        checkIndex(index, size);
        int value = data[index];
        System.arraycopy(data, index + 1, data, index, size - index - 1);
        size--;
        return value;
    }

    int indexOf(int value) {
        for (int i = 0; i < size; i++) {
            if (data[i] == value) {
                return i;
            }
        }
        return -1;
    }

    boolean contains(int value) {
        return indexOf(value) >= 0;
    }

    void clear() {
        size = 0;
    }

    int[] toArray() {
        return Arrays.copyOf(data, size);
    }

    /// Exposes the backing array for in-place shuffling of `[0, size)`.
    int[] raw() {
        return data;
    }

    /// Hashes the size, then the elements in order.
    void putInto(Hash64 h) {
        h.putInt(size).putInts(data, size);
    }

    /// Hashes the size, then the elements sorted: for a list the rules read as a set (the Spying and Order
    /// histories), so the same position reached in another order meets the same search key.
    void putSortedInto(Hash64 h) {
        var values = toArray();
        Arrays.sort(values);
        h.putInt(values.length).putInts(values, values.length);
    }

    private static void checkIndex(int index, int limit) {
        if (index < 0 || index >= limit) {
            throw new IndexOutOfBoundsException("index " + index + " out of [0, " + limit + ")");
        }
    }
}
