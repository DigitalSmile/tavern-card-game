package io.github.digitalsmile.tavern.app.card.face;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/// The latest `capacity` entries by key, the least recently used dropped first: the portraits kept by
/// [FaceCache] and by the deck builder's grid. Not thread-safe; a caller on several threads locks it.
///
/// @param <K> what an entry is kept by
/// @param <V> what is kept
public final class Lru<K, V> {

    private final Map<K, V> entries;

    /// @throws IllegalArgumentException when `capacity` is below one
    public Lru(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("an LRU of " + capacity + " entries");
        }
        entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > capacity;
            }
        };
    }

    /// The entry of `key`, now the most recently used.
    public Optional<V> get(K key) {
        return Optional.ofNullable(entries.get(key));
    }

    /// Keeps `value` by `key`, the most recently used; drops the least recently used entry when the
    /// capacity is passed.
    public void put(K key, V value) {
        entries.put(key, value);
    }

    public void remove(K key) {
        entries.remove(key);
    }

    public int size() {
        return entries.size();
    }
}
