package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.Objects;

/// A deck kept in the profile (ADR 0075): its name and its cards by id. The ids are resolved
/// against the card pool when the deck is opened or played, so a deck survives a pool that changed.
///
/// @param name the player's name for it, stripped, 1 to [#MAX_NAME] characters
/// @param list leader, stratagem and main cards by id
public record SavedDeck(String name, DeckList list) {

    /// The longest deck name.
    public static final int MAX_NAME = 32;

    public SavedDeck {
        name = Objects.requireNonNull(name, "name").strip();
        if (name.isEmpty() || name.length() > MAX_NAME) {
            throw new IllegalArgumentException("a deck name of 1 to " + MAX_NAME + " characters: '" + name + "'");
        }
        Objects.requireNonNull(list, "list");
    }

    public SavedDeck withName(String value) {
        return new SavedDeck(value, list);
    }
}
