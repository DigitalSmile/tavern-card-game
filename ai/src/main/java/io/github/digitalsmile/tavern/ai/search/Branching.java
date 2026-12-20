package io.github.digitalsmile.tavern.ai.search;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/// Branching control for the turn search (plan section 7).
///
/// - **Identical hand cards** (same definition, power, armor and statuses) are tried once: only
///   the first such instance keeps its plays.
/// - **Row positions**: a unit is tried at the left end, the middle and the right end of each
///   row. Positions only matter for adjacency, and these three cover "next to nothing", "between
///   two units" and both edges.
/// - **Order**: card plays first, then choices, orders, the leader ability, ending the turn and
///   passing, so a search cut short by its budget has looked at card plays first.
public final class Branching {

    private Branching() {
    }

    private record CardKey(int defId, int power, int armor, int statuses) {
    }

    private record Slot(int instanceId, Row row) {
    }

    /// The actions worth searching, in search order; a subset of `legal`.
    public static List<Action> prune(GameState state, List<Action> legal) {
        var representative = new HashMap<CardKey, Integer>();
        var rightEnd = new HashMap<Slot, Integer>();
        for (var action : legal) {
            switch (action) {
                case PlayCard(int id, Row row, int index) -> {
                    representative.putIfAbsent(key(state, id), id);
                    rightEnd.merge(new Slot(id, row), index, Math::max);
                }
                case PlaySpecial(int id) -> representative.putIfAbsent(key(state, id), id);
                default -> {
                }
            }
        }
        Set<Integer> kept = new HashSet<>(representative.values());
        var pruned = new ArrayList<Action>();
        for (var action : legal) {
            boolean keep = switch (action) {
                case PlayCard(int id, Row row, int index) ->
                        kept.contains(id) && usefulIndex(index, rightEnd.get(new Slot(id, row)));
                case PlaySpecial(int id) -> kept.contains(id);
                default -> true;
            };
            if (keep) {
                pruned.add(action);
            }
        }
        pruned.sort(Comparator.comparingInt(Branching::rank));
        return List.copyOf(pruned);
    }

    private static boolean usefulIndex(int index, int rightEnd) {
        return index == 0 || index == rightEnd || index == rightEnd / 2;
    }

    private static CardKey key(GameState state, int id) {
        return new CardKey(state.def(id).id(), state.power(id), state.armor(id), state.statuses(id));
    }

    /// Search order; the sort is stable, so equal ranks keep the engine's order.
    private static int rank(Action action) {
        return switch (action) {
            case PlayCard _, PlaySpecial _ -> 0;
            case Choose _ -> 1;
            case UseOrder _ -> 2;
            case UseLeader _ -> 3;
            case EndTurn _ -> 4;
            case Pass _ -> 5;
            case Mulligan _, EndMulligan _ -> 6;
        };
    }
}
