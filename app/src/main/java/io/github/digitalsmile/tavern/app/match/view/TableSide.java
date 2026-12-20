package io.github.digitalsmile.tavern.app.match.view;

/// A side of the table as the viewer sees it (ADR 0046): theirs, near, or the other one, far.
public enum TableSide {
    PLAYER,
    OPPONENT;

    /// The seat of the rules' side `side` seen from `viewer`.
    public static TableSide of(int side, int viewer) {
        return side == viewer ? PLAYER : OPPONENT;
    }

    /// The rules' side of this seat seen from `viewer`.
    public int side(int viewer) {
        return this == PLAYER ? viewer : 1 - viewer;
    }

    public TableSide other() {
        return this == PLAYER ? OPPONENT : PLAYER;
    }
}
