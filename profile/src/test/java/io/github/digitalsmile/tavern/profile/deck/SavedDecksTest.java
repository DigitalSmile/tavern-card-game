package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.rules.replay.DeckList;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SavedDecksTest {

    private static SavedDeck deck(String name) {
        return new SavedDeck(name, new DeckList(1, 2, List.of(3)));
    }

    private static final SavedDecks THREE = SavedDecks.of(deck("a")).add(deck("b")).add(deck("c"));

    @Test
    void addingSelectsTheNewDeck() {
        assertEquals(2, THREE.selected());
        assertEquals(Optional.of(deck("c")), THREE.selectedDeck());
        assertEquals(Optional.empty(), SavedDecks.EMPTY.selectedDeck());
    }

    @Test
    void removingKeepsTheSelectionOnItsDeck() {
        assertEquals(deck("c"), THREE.remove(0).selectedDeck().orElseThrow());
        assertEquals(deck("a"), THREE.select(0).remove(2).selectedDeck().orElseThrow());
        assertEquals(deck("a"), THREE.select(1).remove(1).selectedDeck().orElseThrow(), "the one before");
        assertEquals(deck("b"), THREE.select(0).remove(0).selectedDeck().orElseThrow(), "the first goes, the next");
        assertEquals(SavedDecks.EMPTY, SavedDecks.of(deck("a")).remove(0));
    }

    @Test
    void replaceKeepsTheSelection() {
        var replaced = THREE.select(1).replace(0, deck("z"));
        assertEquals(List.of(deck("z"), deck("b"), deck("c")), replaced.decks());
        assertEquals(1, replaced.selected());
    }

    @Test
    void theSelectionIsInRange() {
        assertThrows(IndexOutOfBoundsException.class, () -> THREE.select(3));
        assertThrows(IndexOutOfBoundsException.class, () -> new SavedDecks(List.of(), 1));
    }

    @Test
    void namesAreStrippedAndBounded() {
        assertEquals("Siege", new SavedDeck("  Siege ", new DeckList(1, 2, List.of())).name());
        assertThrows(IllegalArgumentException.class, () -> deck("   "));
        assertThrows(IllegalArgumentException.class, () -> deck("x".repeat(SavedDeck.MAX_NAME + 1)));
    }
}
