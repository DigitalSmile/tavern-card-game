package io.github.digitalsmile.gwent.app.home;

import io.github.digitalsmile.gwent.app.deck.DeckKind;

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

    /// A new deck of `kind`: its leader is chosen first (ADR 0077).
    record NewDeck(DeckKind kind) implements Page {
        public NewDeck {
            Objects.requireNonNull(kind, "kind");
        }
    }

    /// The collection browser (ADR 0078).
    record Collection() implements Page {
    }

    /// Free play's setup and its decks (ADR 0078).
    record FreePlay() implements Page {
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
