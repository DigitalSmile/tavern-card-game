package io.github.digitalsmile.tavern.host.seat;

import io.github.digitalsmile.tavern.host.view.Viewer;

/// One side of a match (game-flow section 2), filled by an [Occupant]: the local player, a remote
/// player or a Character.
public enum Seat {
    /// Player 0 of the engine.
    FIRST,
    /// Player 1 of the engine.
    SECOND;

    /// The engine's player number.
    public int player() {
        return ordinal();
    }

    /// The Seat across the table.
    public Seat other() {
        return this == FIRST ? SECOND : FIRST;
    }

    /// Who this Seat's Views are made for.
    public Viewer viewer() {
        return Viewer.of(player());
    }

    /// The Seat of the engine's player 0 or 1.
    public static Seat of(int player) {
        return switch (player) {
            case 0 -> FIRST;
            case 1 -> SECOND;
            default -> throw new IllegalArgumentException("no player " + player);
        };
    }
}
