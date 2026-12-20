package io.github.digitalsmile.tavern.rules.state;

/// Coarse match phase; decides which actions are legal.
public enum Phase {
    /// Created but not started by the engine: decks are unshuffled, no coin flip yet.
    SETUP,
    /// Round-start mulligan; the active player mulligans, then the other one.
    MULLIGAN,
    /// Turns: the active player plays a card or passes.
    PLAYING,
    /// Match decided; no further actions.
    MATCH_OVER
}
