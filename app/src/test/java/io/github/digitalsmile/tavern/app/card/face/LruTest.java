package io.github.digitalsmile.tavern.app.card.face;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LruTest {

    @Test
    void theLeastRecentlyUsedEntryIsDroppedFirst() {
        var lru = new Lru<Integer, String>(2);
        lru.put(1, "one");
        lru.put(2, "two");
        assertEquals(Optional.of("one"), lru.get(1), "using 1 makes 2 the eldest");
        lru.put(3, "three");
        assertEquals(2, lru.size());
        assertTrue(lru.get(2).isEmpty());
        assertEquals(Optional.of("one"), lru.get(1));
        assertEquals(Optional.of("three"), lru.get(3));
        lru.remove(1);
        assertTrue(lru.get(1).isEmpty());
        assertEquals(1, lru.size());
    }

    @Test
    void anLruKeepsAtLeastOne() {
        assertThrows(IllegalArgumentException.class, () -> new Lru<Integer, String>(0));
    }
}
