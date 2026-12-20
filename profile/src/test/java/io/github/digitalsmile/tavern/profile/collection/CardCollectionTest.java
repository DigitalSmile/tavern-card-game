package io.github.digitalsmile.tavern.profile.collection;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardCollectionTest {

    @Test
    void countingCountsEachOccurrence() {
        var collection = CardCollection.counting(List.of(5, 3, 5, 7));
        assertEquals(Map.of(3, 1, 5, 2, 7, 1), collection.copies());
        assertEquals(2, collection.copies(5));
        assertEquals(0, collection.copies(4));
        assertTrue(collection.owns(3));
        assertFalse(collection.owns(4));
        assertEquals(3, collection.distinct());
    }

    @Test
    void addGivesOneMoreCopyAndLeavesTheOriginal() {
        var collection = CardCollection.of(Map.of(1, 1));
        var more = collection.add(1).add(2);
        assertEquals(Map.of(1, 2, 2, 1), more.copies());
        assertEquals(Map.of(1, 1), collection.copies());
    }

    @Test
    void everythingOwnsWithoutLimit() {
        assertEquals(Integer.MAX_VALUE, CardCollection.EVERYTHING.copies(123));
        assertSame(CardCollection.EVERYTHING, CardCollection.EVERYTHING.add(123));
        assertFalse(CardCollection.EMPTY.owns(123));
    }

    @Test
    void countsMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> CardCollection.of(Map.of(1, 0)));
        assertThrows(IllegalArgumentException.class, () -> new CardCollection(new TreeMap<>(Map.of(1, 1)), true));
    }
}
