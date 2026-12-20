package io.github.digitalsmile.tavern.tournament.bracket;

/// Where an entrant finished, as the Cup bonus counts it (game-flow 4.1).
public enum Placing {
    WINNER,
    /// The losing finalist; in a league, the runner-up.
    FINALIST,
    /// A losing semi-finalist; in a league, third or fourth.
    SEMIFINALIST,
    NONE
}
