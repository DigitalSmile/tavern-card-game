package io.github.digitalsmile.tavern.net.lobby.deck;

import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.Objects;

/// Why the host's Deck validator refused a Lineup (game-flow section 8, ADR 0199), or a `run`'s repair of a deck
/// (ADR 0231). `deck` counts the Lineup's decks from 0.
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

    /// In a `run`, the deck holds more copies of `card` than the cards it may be built from: the Starter pool for
    /// a starting deck, the person's Collection later (ADR 0231).
    record NotOwned(int deck, int card, int wanted, int held) implements LineupProblem {
    }

    /// The Pot payment is no Unbound card of the Pot's band out of the Lineup's cards, nor two of the band below;
    /// or the game has no Pot (ADR 0231).
    record NotAPayment(Stake pot) implements LineupProblem {

        public NotAPayment {
            Objects.requireNonNull(pot, "pot");
        }
    }

    /// A repair names no deck of the person's Lineup (ADR 0231).
    record NoSuchDeck(String id) implements LineupProblem {

        public NoSuchDeck {
            Objects.requireNonNull(id, "id");
        }
    }

    /// A repair changes the deck's leader ability: a deck is repaired around it (ADR 0231).
    record OtherLeader(int deck) implements LineupProblem {
    }

    /// A repair while the person plays a Series, or outside a `run`'s Cup: decks are repaired between Series
    /// (ADR 0231).
    record NotNow() implements LineupProblem {
    }
}
