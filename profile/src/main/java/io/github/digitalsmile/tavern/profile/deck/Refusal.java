package io.github.digitalsmile.tavern.profile.deck;

/// Why the [DeckBuilder] does not take a card (ADR 0075), in the order it checks.
public enum Refusal {
    /// Not in the pool, a token, or not implemented (the coverage gate, plan section 5).
    NOT_COLLECTIBLE,
    /// A leader ability or stratagem offered as a main card, or another type offered for those slots.
    WRONG_SLOT,
    /// Neither the deck's faction nor Neutral; for a leader, another faction than the deck's.
    OTHER_FACTION,
    /// The collection holds no copy.
    NOT_OWNED,
    /// The deck already holds every copy allowed: the rule's (bronze ×2, gold ×1) or the owned ones.
    NO_COPIES_LEFT,
    /// The deck holds [DeckBuilder#MAX_CARDS] cards.
    DECK_FULL,
    /// Under `off-faction = limited` the deck holds the most Off-faction cards it may (ADR 0184).
    TOO_MANY_OFF_FACTION,
    /// The card costs more provisions than the deck has left.
    NO_PROVISIONS
}
