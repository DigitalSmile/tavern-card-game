package io.github.digitalsmile.tavern.render.board;

/// Where on the board a card lies. The scene's own vocabulary: `:app` maps the rules' zones onto it.
public enum Lane {
    OPPONENT_HAND(10, false),
    OPPONENT_RANGED(9, true),
    OPPONENT_MELEE(9, true),
    PLAYER_MELEE(9, true),
    PLAYER_RANGED(9, true),
    PLAYER_HAND(10, false);

    private final int capacity;
    private final boolean row;

    Lane(int capacity, boolean row) {
        this.capacity = capacity;
        this.row = row;
    }

    /// How many cards it holds: 9 on a row (plan section 3), 10 in a hand.
    public int capacity() {
        return capacity;
    }

    /// A board row, as opposed to a hand.
    public boolean isRow() {
        return row;
    }
}
