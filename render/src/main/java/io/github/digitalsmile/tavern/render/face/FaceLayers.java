package io.github.digitalsmile.tavern.render.face;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/// Which face key holds which layer of the face texture array (ADR 0049), with the frame each layer
/// was last drawn in. A new face takes a free layer, else the one drawn longest ago, never one
/// drawn in the frame being made.
public final class FaceLayers {

    private final long[] keys;
    private final long[] used;
    private final Map<Long, Integer> layers = new HashMap<>();

    public FaceLayers(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("a face array of " + capacity + " layers");
        }
        keys = new long[capacity];
        used = new long[capacity];
        Arrays.fill(used, Long.MIN_VALUE);
    }

    public int capacity() {
        return keys.length;
    }

    /// How many layers hold a face.
    public int resident() {
        return layers.size();
    }

    /// The layer of `key`, marked as drawn in `frame`; empty when it has none.
    public OptionalInt find(long key, long frame) {
        var layer = layers.get(key);
        if (layer == null) {
            return OptionalInt.empty();
        }
        used[layer] = frame;
        return OptionalInt.of(layer);
    }

    /// A layer for `key`, drawn in `frame`: a free one, else the one drawn longest ago, whose face
    /// is forgotten. Empty when every layer is drawn in `frame`.
    public OptionalInt admit(long key, long frame) {
        var held = find(key, frame);
        if (held.isPresent()) {
            return held;
        }
        int victim = -1;
        for (int layer = 0; layer < keys.length; layer++) {
            if (used[layer] != frame && (victim < 0 || used[layer] < used[victim])) {
                victim = layer;
            }
        }
        if (victim < 0) {
            return OptionalInt.empty();
        }
        if (used[victim] != Long.MIN_VALUE) {
            layers.remove(keys[victim]);
        }
        keys[victim] = key;
        used[victim] = frame;
        layers.put(key, victim);
        return OptionalInt.of(victim);
    }

    /// Forgets every face: the array was made anew.
    public void clear() {
        layers.clear();
        Arrays.fill(used, Long.MIN_VALUE);
    }
}
