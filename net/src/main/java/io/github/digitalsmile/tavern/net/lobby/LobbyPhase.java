package io.github.digitalsmile.tavern.net.lobby;

/// Where a multiplayer game stands (game-flow 7.5, ADR 0199).
public enum LobbyPhase {
    /// People join and say they are ready; the host starts when all are.
    GATHERING,
    /// Everyone builds their Lineup at the same time, hidden from the others, under the deck timer.
    DECKS,
    /// Every Lineup is in: the Series is played.
    PLAYING,
    /// The host's owner paused the Cup (ADR 0232): its Series stop at their next point between Matches, then it is
    /// saved and the lobby closes.
    PAUSING,
    /// The Cup is saved; in a lobby loaded from the save, its people rejoin and the owner resumes it once all are
    /// back and ready.
    PAUSED,
    /// The game is over.
    OVER
}
