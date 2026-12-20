package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.roster.dossier.MatchRead;

/// How a Match ended for the player, as Score counts it (game-flow 4.1's `R`).
public enum Result {
    /// Won without losing a round.
    WIN_2_0(1.25, 1),
    /// Won, losing a round.
    WIN_2_1(1.0, 1),
    DRAW(0.4, 0.5),
    /// Lost, winning a round.
    LOSS_1_2(0.2, 0),
    /// Lost without winning a round.
    LOSS_0_2(0, 0);

    private final double scoreFactor;
    private final double elo;

    Result(double scoreFactor, double elo) {
        this.scoreFactor = scoreFactor;
        this.elo = elo;
    }

    /// Score's `R`.
    public double scoreFactor() {
        return scoreFactor;
    }

    /// What the Elo rule counts it as: 1, ½ or 0.
    public double elo() {
        return elo;
    }

    public boolean won() {
        return this == WIN_2_0 || this == WIN_2_1;
    }

    public boolean lost() {
        return this == LOSS_1_2 || this == LOSS_0_2;
    }

    /// The result of `read`.
    public static Result of(MatchRead read) {
        if (read.drawn()) {
            return DRAW;
        }
        if (read.won()) {
            return read.opponentRoundWins() == 0 ? WIN_2_0 : WIN_2_1;
        }
        return read.roundWins() > 0 ? LOSS_1_2 : LOSS_0_2;
    }
}
