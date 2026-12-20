package io.github.digitalsmile.tavern.tournament.cup;

/// The structure of a Cup's Series (game-flow glossary: Bracket).
public enum BracketKind {
    /// Losing a Series ends the Cup for that entrant.
    KNOCKOUT,
    /// Every pair plays one Series; nobody is eliminated.
    LEAGUE
}
