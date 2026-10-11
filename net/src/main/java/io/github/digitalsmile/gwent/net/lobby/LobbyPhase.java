package io.github.digitalsmile.gwent.net.lobby;

/// Where a multiplayer game stands (game-flow 7.5, ADR 0199).
public enum LobbyPhase {
    /// People join and say they are ready; the host starts when all are.
    GATHERING,
    /// Everyone builds their Lineup at the same time, hidden from the others, under the deck timer.
    DECKS,
    /// Every Lineup is in: the Series is played.
    PLAYING,
    /// The game is over.
    OVER
}
