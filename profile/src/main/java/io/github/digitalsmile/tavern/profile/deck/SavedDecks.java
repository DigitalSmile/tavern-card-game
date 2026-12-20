package io.github.digitalsmile.tavern.profile.deck;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The profile's decks in the player's order, and the one selected to play (ADR 0075).
///
/// @param decks    the decks, in order
/// @param selected index of the selected deck; 0 when there are none
public record SavedDecks(List<SavedDeck> decks, int selected) {

    /// No decks.
    public static final SavedDecks EMPTY = new SavedDecks(List.of(), 0);

    public SavedDecks {
        decks = List.copyOf(decks);
        if (selected < 0 || selected >= Math.max(1, decks.size())) {
            throw new IndexOutOfBoundsException("deck " + selected + " of " + decks.size());
        }
    }

    /// One deck, selected.
    public static SavedDecks of(SavedDeck deck) {
        return new SavedDecks(List.of(Objects.requireNonNull(deck, "deck")), 0);
    }

    public int size() {
        return decks.size();
    }

    public boolean isEmpty() {
        return decks.isEmpty();
    }

    public SavedDeck get(int index) {
        return decks.get(index);
    }

    /// The deck to play, if there is one.
    public Optional<SavedDeck> selectedDeck() {
        return decks.isEmpty() ? Optional.empty() : Optional.of(decks.get(selected));
    }

    /// These decks with `deck` at the end, selected.
    public SavedDecks add(SavedDeck deck) {
        var more = new ArrayList<>(decks);
        more.add(Objects.requireNonNull(deck, "deck"));
        return new SavedDecks(more, more.size() - 1);
    }

    /// These decks with `deck` in place of the one at `index`; the selection stays.
    public SavedDecks replace(int index, SavedDeck deck) {
        var changed = new ArrayList<>(decks);
        changed.set(index, Objects.requireNonNull(deck, "deck"));
        return new SavedDecks(changed, selected);
    }

    /// These decks without the one at `index`. The selection follows its deck, or moves to the deck
    /// before the removed one when that was selected.
    public SavedDecks remove(int index) {
        var fewer = new ArrayList<>(decks);
        fewer.remove(index);
        int next = selected > index || (selected == index && selected > 0) ? selected - 1 : selected;
        return new SavedDecks(fewer, Math.min(next, Math.max(0, fewer.size() - 1)));
    }

    /// These decks with the one at `index` selected.
    public SavedDecks select(int index) {
        return new SavedDecks(decks, index);
    }
}
