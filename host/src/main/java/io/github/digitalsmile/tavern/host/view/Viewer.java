package io.github.digitalsmile.tavern.host.view;

import java.util.OptionalInt;

/// Who a [View] is made for: one of the two players, or a spectator who sees public information only
/// (game-flow section 8).
public enum Viewer {
    /// Player 0.
    FIRST(0),
    /// Player 1.
    SECOND(1),
    /// Someone at neither Seat: an eliminated entrant, an invited spectator, a replay viewer.
    SPECTATOR(-1);

    private final int player;

    Viewer(int player) {
        this.player = player;
    }

    /// The player this viewer is, empty for a spectator.
    public OptionalInt player() {
        return player < 0 ? OptionalInt.empty() : OptionalInt.of(player);
    }

    /// Whether this viewer is `player`.
    public boolean is(int player) {
        return this.player >= 0 && this.player == player;
    }

    /// The viewer of player 0 or 1.
    public static Viewer of(int player) {
        return switch (player) {
            case 0 -> FIRST;
            case 1 -> SECOND;
            default -> throw new IllegalArgumentException("no player " + player);
        };
    }
}
