package io.github.digitalsmile.gwent.net.lobby.deck;

import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.DeckViolation;

import java.util.Objects;

/// Why the host's Deck validator refused a Lineup (game-flow section 8, ADR 0199). `deck` counts the
/// Lineup's decks from 0.
public sealed interface LineupProblem {

    /// The Lineup holds `count` decks where the format asks for `expected`.
    record WrongCount(int count, int expected) implements LineupProblem {
    }

    /// No Predefined deck has the id.
    record UnknownDeck(int deck, String id) implements LineupProblem {

        public UnknownDeck {
            Objects.requireNonNull(id, "id");
        }
    }

    /// A built deck where Classic takes Predefined decks only.
    record NotPredefined(int deck) implements LineupProblem {
    }

    /// A card id no card has.
    record UnknownCard(int deck, int cardId) implements LineupProblem {
    }

    /// A second deck of a Home faction already in the Lineup.
    record SameFaction(int deck, Faction faction) implements LineupProblem {

        public SameFaction {
            Objects.requireNonNull(faction, "faction");
        }
    }

    /// The deck breaks a deck building rule.
    record Invalid(int deck, DeckViolation violation) implements LineupProblem {

        public Invalid {
            Objects.requireNonNull(violation, "violation");
        }
    }
}
