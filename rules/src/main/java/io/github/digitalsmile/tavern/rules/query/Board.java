package io.github.digitalsmile.tavern.rules.query;

import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/// Board queries for scripts and the engine, over a read-only [GameView]. Only the single-target picks
/// ([#highestOne], [#lowestOne], [#pickTied]) take the [GameState]: a tie may draw from its PRNG, so
/// scripts reach them through `EffectContext`. Every list is in board order: side 0 before side 1,
/// melee before ranged, left to right, so results are deterministic.
public final class Board {

    private Board() {
    }

    /// Units on one row.
    public static List<Integer> row(GameView state, int side, Row row) {
        var ids = new ArrayList<Integer>();
        for (int id : state.cards(side, row.zone())) {
            if (state.def(id).type() == CardType.UNIT) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// Every card on one side's rows (units, placed stratagems, artifacts), melee first.
    public static List<Integer> cards(GameView state, int side) {
        var ids = new ArrayList<Integer>();
        for (var row : Row.values()) {
            for (int id : state.cards(side, row.zone())) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// Units on one side.
    public static List<Integer> units(GameView state, int side) {
        var ids = new ArrayList<Integer>();
        for (var row : Row.values()) {
            ids.addAll(row(state, side, row));
        }
        return ids;
    }

    /// Units on both sides.
    public static List<Integer> units(GameView state) {
        var ids = new ArrayList<>(units(state, 0));
        ids.addAll(units(state, 1));
        return ids;
    }

    /// Whether the instance is on a board row.
    public static boolean isOnBoard(GameView state, int id) {
        return state.zoneOf(id).isRow();
    }

    /// The row holding the instance, empty off the board.
    public static Optional<Row> rowOf(GameView state, int id) {
        return state.zoneOf(id).row();
    }

    /// The units directly left and right of a board unit, left first.
    public static List<Integer> adjacent(GameView state, int id) {
        var row = rowOf(state, id);
        if (row.isEmpty()) {
            return List.of();
        }
        var units = row(state, state.sideOf(id), row.get());
        int index = units.indexOf(id);
        var ids = new ArrayList<Integer>(2);
        int left = leftAt(units, index);
        if (left >= 0) {
            ids.add(left);
        }
        int right = rightAt(units, index);
        if (right >= 0) {
            ids.add(right);
        }
        return ids;
    }

    /// The unit directly left of a board unit, if any.
    public static Optional<Integer> leftOf(GameView state, int id) {
        return rowOf(state, id).map(row -> row(state, state.sideOf(id), row))
                .flatMap(units -> present(leftAt(units, units.indexOf(id))));
    }

    /// The unit directly right of a board unit, if any.
    public static Optional<Integer> rightOf(GameView state, int id) {
        return rowOf(state, id).map(row -> row(state, state.sideOf(id), row))
                .flatMap(units -> present(rightAt(units, units.indexOf(id))));
    }

    /// The id just left of position `index` in `units` (a row's units, [#row]); -1 at the left end
    /// and for `index` -1 (an id `indexOf` did not find).
    public static int leftAt(List<Integer> units, int index) {
        return index > 0 ? units.get(index - 1) : -1;
    }

    /// The id just right of position `index` in `units` (a row's units, [#row]); -1 at the right end
    /// and for `index` -1 (an id `indexOf` did not find).
    public static int rightAt(List<Integer> units, int index) {
        return index >= 0 && index + 1 < units.size() ? units.get(index + 1) : -1;
    }

    /// Unit cards in a player's hand, in hand order.
    public static List<Integer> handUnits(GameView state, int side) {
        var ids = new ArrayList<Integer>();
        for (int id : state.cards(side, Zone.HAND)) {
            if (state.def(id).type() == CardType.UNIT) {
                ids.add(id);
            }
        }
        return ids;
    }

    /// The units with the highest power among `ids` (all of them on a tie), in the given order.
    public static List<Integer> highestPower(GameView state, Collection<Integer> ids) {
        return extreme(state, ids, Comparator.naturalOrder());
    }

    /// The units with the lowest power among `ids` (all of them on a tie), in the given order.
    public static List<Integer> lowestPower(GameView state, Collection<Integer> ids) {
        return extreme(state, ids, Comparator.reverseOrder());
    }

    /// The unit a single-target "highest-power" effect picks among `ids` ([#pickTied]).
    public static Optional<Integer> highestOne(GameState state, Collection<Integer> ids) {
        return pickTied(state, highestPower(state, ids));
    }

    /// The unit a single-target "lowest-power" effect picks among `ids` ([#pickTied]).
    public static Optional<Integer> lowestOne(GameState state, Collection<Integer> ids) {
        return pickTied(state, lowestPower(state, ids));
    }

    /// One of `tied`: the first (board order), or with rule variant `RANDOM_TIES` (ADR 0036) a random
    /// one drawn with the match PRNG; empty when `tied` is. Call it only while resolving an effect: the
    /// random draw changes the state.
    public static Optional<Integer> pickTied(GameState state, List<Integer> tied) {
        if (tied.isEmpty()) {
            return Optional.empty();
        }
        if (tied.size() == 1 || !state.rules().has(RuleVariant.RANDOM_TIES)) {
            return Optional.of(tied.getFirst());
        }
        return Optional.of(tied.get(state.rng().nextInt(tied.size())));
    }

    /// Whether the unit's power is above its base power.
    public static boolean isBoosted(GameView state, int id) {
        return state.power(id) > state.basePower(id);
    }

    private static Optional<Integer> present(int id) {
        return id >= 0 ? Optional.of(id) : Optional.empty();
    }

    private static List<Integer> extreme(GameView state, Collection<Integer> ids, Comparator<Integer> order) {
        var best = ids.stream().map(state::power).max(order);
        return best.map(b -> ids.stream().filter(id -> state.power(id) == b).toList()).orElse(List.of());
    }
}
