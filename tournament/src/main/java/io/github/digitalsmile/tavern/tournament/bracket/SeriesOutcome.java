package io.github.digitalsmile.tavern.tournament.bracket;

import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.Objects;

/// How a Series ended, as a Bracket counts it: who took it, the Matches each won, and the Score each
/// earned by game-flow 4.1 at Normal (ADR 0167).
///
/// @param winner  the entrant who took the Series
/// @param winsA   the Matches A won
/// @param winsB   the Matches B won
/// @param pointsA the Score A earned
/// @param pointsB the Score B earned
public record SeriesOutcome(Side winner, int winsA, int winsB, int pointsA, int pointsB) {

    public SeriesOutcome {
        Objects.requireNonNull(winner, "winner");
        if (winsA < 0 || winsB < 0 || pointsA < 0 || pointsB < 0) {
            throw new IllegalArgumentException("a negative count");
        }
    }

    public int wins(Side side) {
        return side == Side.A ? winsA : winsB;
    }

    public int points(Side side) {
        return side == Side.A ? pointsA : pointsB;
    }
}
