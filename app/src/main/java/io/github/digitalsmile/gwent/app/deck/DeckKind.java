package io.github.digitalsmile.gwent.app.deck;

/// Which of the profile's deck lists a deck belongs to (ADR 0078).
public enum DeckKind {
    /// Built from the player's collection; the main menu plays the selected one.
    COLLECTION,
    /// Built from every implemented card, for free play only.
    FREE_PLAY
}
