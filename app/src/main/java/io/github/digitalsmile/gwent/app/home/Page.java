package io.github.digitalsmile.gwent.app.home;

import java.util.Objects;

/// Where the main menu is (ADR 0076).
public sealed interface Page {

    /// The profile cannot be read; it may be set aside for a new one.
    record Unreadable(String reason) implements Page {
        public Unreadable {
            Objects.requireNonNull(reason, "reason");
        }
    }

    /// A new player chooses a starter deck.
    record Starter() implements Page {
    }

    /// The main menu: play, the decks, the language.
    record Main() implements Page {
    }

    /// The deck list.
    record Decks() implements Page {
    }

    /// A new deck: its leader is chosen first (ADR 0077).
    record NewDeck() implements Page {
    }

    /// The deck builder (ADR 0077).
    record Building() implements Page {
    }

    /// A match is on.
    record Playing(MatchDecks decks) implements Page {
        public Playing {
            Objects.requireNonNull(decks, "decks");
        }
    }
}
