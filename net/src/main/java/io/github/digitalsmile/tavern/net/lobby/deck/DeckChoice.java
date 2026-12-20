package io.github.digitalsmile.tavern.net.lobby.deck;

import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.Objects;

/// One deck of the Lineup a person registers (game-flow 7.5, ADR 0199): a Predefined deck by id, as
/// Classic asks, or a deck they built (Modern).
public sealed interface DeckChoice {

    /// The Predefined deck `id` of the deck pool.
    record Predefined(String id) implements DeckChoice {

        public Predefined {
            Objects.requireNonNull(id, "id");
        }
    }

    /// A deck built from the card pool: its name and its cards.
    ///
    /// @param name 1 to [#MAX_NAME] characters
    record Built(String name, DeckList list) implements DeckChoice {

        /// The longest name of a built deck.
        public static final int MAX_NAME = 40;

        public Built {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(list, "list");
            if (name.isBlank() || name.length() > MAX_NAME || name.codePoints().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException("not a deck name: '" + name + "'");
            }
        }
    }
}
