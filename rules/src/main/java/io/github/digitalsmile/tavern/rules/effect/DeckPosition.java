package io.github.digitalsmile.tavern.rules.effect;

/// Where a card put into a deck goes. The ordinal is hashed; append only.
public enum DeckPosition {
    /// A random position (match PRNG): "shuffle into your deck".
    RANDOM,
    /// On top: drawn next.
    TOP,
    /// At the bottom.
    BOTTOM
}
