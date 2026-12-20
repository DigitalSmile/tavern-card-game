package io.github.digitalsmile.tavern.rules.deck;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;

/// One reason why a [Deck] is not legal under a ruleset; produced by [DeckValidator].
public sealed interface DeckViolation {

    /// Deck slot of a card.
    enum Slot {
        LEADER,
        STRATAGEM,
        MAIN
    }

    /// A card of the wrong type sits in a slot (e.g. a stratagem among the main cards).
    record WrongCardType(Slot slot, int cardId, CardType type) implements DeckViolation {
    }

    /// The leader ability belongs to Neutral, so the deck has no faction.
    record NeutralLeader(int cardId) implements DeckViolation {
    }

    /// A card is neither of the leader's faction nor Neutral.
    record ForeignFaction(int cardId, Faction faction, Faction deckFaction) implements DeckViolation {
    }

    /// More Off-faction cards than `limited` allows (ADR 0180).
    record TooManyOffFaction(int count, int maximum) implements DeckViolation {
    }

    /// Fewer main cards than the minimum.
    record TooFewCards(int count, int minimum) implements DeckViolation {
    }

    /// Fewer units than the minimum.
    record TooFewUnits(int count, int minimum) implements DeckViolation {
    }

    /// Main cards plus stratagem cost more provisions than the limit (the allowance + the leader bonus).
    record ProvisionsExceeded(int total, int limit) implements DeckViolation {
    }

    /// More copies of one card than its color allows.
    record TooManyCopies(int cardId, CardColor color, int count, int maximum) implements DeckViolation {
    }

    /// A card without a script (coverage gate, plan section 5).
    record NotImplemented(int cardId) implements DeckViolation {
    }

    /// English one-line description for logs and the deck builder's fallback text.
    default String message() {
        return switch (this) {
            case WrongCardType(Slot slot, int id, CardType type) ->
                    "card " + id + " of type " + type + " cannot fill the " + slot + " slot";
            case NeutralLeader(int id) -> "leader " + id + " is Neutral; a deck needs a faction leader";
            case ForeignFaction(int id, Faction faction, Faction deckFaction) ->
                    "card " + id + " belongs to " + faction + ", the deck is " + deckFaction;
            case TooManyOffFaction(int count, int maximum) ->
                    "deck has " + count + " Off-faction cards, at most " + maximum + " allowed";
            case TooFewCards(int count, int minimum) -> "deck has " + count + " cards, needs at least " + minimum;
            case TooFewUnits(int count, int minimum) -> "deck has " + count + " units, needs at least " + minimum;
            case ProvisionsExceeded(int total, int limit) -> "deck costs " + total + " provisions, limit is " + limit;
            case TooManyCopies(int id, CardColor color, int count, int maximum) ->
                    count + " copies of " + color + " card " + id + ", at most " + maximum + " allowed";
            case NotImplemented(int id) -> "card " + id + " is not implemented yet";
        };
    }
}
