package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// What the board's signs show (ADR 0056): both sides' totals and crowns, whose turn the coin shows
/// and how far it has turned over, each row's total and each pile's count. The scene draws them as
/// props: the score medallions, the crowns and the coin in the right column, a tile at the end of
/// each row, a diamond on each pile.
///
/// @param turn    whose turn it is; empty before the coin is tossed and after the match
/// @param turning the coin turning over to `turn`, from 0 (the turn just began) to 1 (done)
/// @param rows    each row lane's total; a row not in the map shows 0
/// @param piles   each pile's count; a pile not in the map shows 0
public record TableSigns(SideSigns near, SideSigns far, Optional<Side> turn, double turning, Map<Lane, Integer> rows,
                         Map<Pile, Integer> piles) {

    /// Before anything is dealt.
    public static final TableSigns EMPTY = new TableSigns(SideSigns.EMPTY, SideSigns.EMPTY, Optional.empty(), 1,
            Map.of(), Map.of());

    public TableSigns {
        Objects.requireNonNull(near, "near");
        Objects.requireNonNull(far, "far");
        Objects.requireNonNull(turn, "turn");
        turning = Math.clamp(turning, 0, 1);
        rows = Map.copyOf(rows);
        piles = Map.copyOf(piles);
    }

    public SideSigns side(Side side) {
        return side == Side.NEAR ? near : far;
    }

    /// Whether `side`'s total is above the other's.
    public boolean leading(Side side) {
        return side(side).total() > side(side.other()).total();
    }

    public int row(Lane lane) {
        return rows.getOrDefault(lane, 0);
    }

    public int pile(Pile pile) {
        return piles.getOrDefault(pile, 0);
    }
}
