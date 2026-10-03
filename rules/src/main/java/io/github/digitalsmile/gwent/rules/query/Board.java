package io.github.digitalsmile.gwent.rules.query;

import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/// Read-only board queries for scripts and the engine. Every list is in board order: side 0
/// before side 1, melee before ranged, left to right, so results are deterministic.
public final class Board {

    private Board() {
    }

    /// Units on one row.
    public static List<Integer> row(GameState state, int side, Row row) {
        var ids = new ArrayList<Integer>();
        for (int id : state.cards(side, row.zone())) {
            if (state.def(id).type() == CardType.UNIT) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// Every card on one side's rows (units, placed stratagems, artifacts), melee first.
    public static List<Integer> cards(GameState state, int side) {
        var ids = new ArrayList<Integer>();
        for (var row : Row.values()) {
            for (int id : state.cards(side, row.zone())) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// Units on one side.
    public static List<Integer> units(GameState state, int side) {
        var ids = new ArrayList<Integer>();
        for (var row : Row.values()) {
            ids.addAll(row(state, side, row));
        }
        return ids;
    }

    /// Units on both sides.
    public static List<Integer> units(GameState state) {
        var ids = new ArrayList<>(units(state, 0));
        ids.addAll(units(state, 1));
        return ids;
    }

    /// Whether the instance is on a board row.
    public static boolean isOnBoard(GameState state, int id) {
        return state.zoneOf(id).isRow();
    }

    /// The row holding the instance, empty off the board.
    public static Optional<Row> rowOf(GameState state, int id) {
        return state.zoneOf(id).row();
    }

    /// The units directly left and right of a board unit, left first.
    public static List<Integer> adjacent(GameState state, int id) {
        var row = rowOf(state, id);
        if (row.isEmpty()) {
            return List.of();
        }
        var cards = row(state, state.sideOf(id), row.get());
        int index = cards.indexOf(id);
        var ids = new ArrayList<Integer>(2);
        if (index > 0) {
            ids.add(cards.get(index - 1));
        }
        if (index >= 0 && index + 1 < cards.size()) {
            ids.add(cards.get(index + 1));
        }
        return ids;
    }

    /// The unit directly right of a board unit, if any.
    public static Optional<Integer> rightOf(GameState state, int id) {
        var row = rowOf(state, id);
        if (row.isEmpty()) {
            return Optional.empty();
        }
        var cards = row(state, state.sideOf(id), row.get());
        int index = cards.indexOf(id);
        return index >= 0 && index + 1 < cards.size() ? Optional.of(cards.get(index + 1)) : Optional.empty();
    }

    /// Unit cards in a player's hand, in hand order.
    public static List<Integer> handUnits(GameState state, int side) {
        var ids = new ArrayList<Integer>();
        for (int id : state.cards(side, Zone.HAND)) {
            if (state.def(id).type() == CardType.UNIT) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// The units with the highest power among `ids` (all of them on a tie), in the given order.
    public static List<Integer> highestPower(GameState state, Collection<Integer> ids) {
        return extreme(state, ids, Comparator.naturalOrder());
    }

    /// The units with the lowest power among `ids` (all of them on a tie), in the given order.
    public static List<Integer> lowestPower(GameState state, Collection<Integer> ids) {
        return extreme(state, ids, Comparator.reverseOrder());
    }

    /// Whether the unit's power is above its base power.
    public static boolean isBoosted(GameState state, int id) {
        return state.power(id) > state.def(id).power();
    }

    private static List<Integer> extreme(GameState state, Collection<Integer> ids, Comparator<Integer> order) {
        var best = ids.stream().map(state::power).max(order);
        return best.map(b -> ids.stream().filter(id -> state.power(id) == b).toList()).orElse(List.of());
    }
}
