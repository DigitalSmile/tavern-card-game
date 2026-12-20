package io.github.digitalsmile.tavern.rules.state;

/// Result of comparing the two players: of a round (by score) or of the match (by round wins).
public enum Outcome {
    PLAYER_0_WINS,
    PLAYER_1_WINS,
    DRAW;

    /// Higher value wins; equal values are a draw.
    public static Outcome compare(int player0, int player1) {
        if (player0 > player1) {
            return PLAYER_0_WINS;
        }
        return player0 < player1 ? PLAYER_1_WINS : DRAW;
    }

    /// The winning player (0 or 1), or -1 for a draw.
    public int winner() {
        return switch (this) {
            case PLAYER_0_WINS -> 0;
            case PLAYER_1_WINS -> 1;
            case DRAW -> -1;
        };
    }

    /// Whether this is a draw.
    public boolean isDraw() {
        return this == DRAW;
    }
}
