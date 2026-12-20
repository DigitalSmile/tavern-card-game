package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.List;

/// What an action is, the same in every sample (ADR 0103): the tree's edges are keyed by it.
///
/// Every sample deals the hidden cards anew, so an instance id means different cards in different
/// samples. A key names a card by what the acting player sees of it instead: its definition, power,
/// armor and statuses, where it is, and on the board its place in the row. A card hidden from the
/// actor (the other player's hand or deck) is only its place. Two identical cards are one key.
sealed interface ActionKey {

    /// A card as the actor sees it; `def` is `-1` for a hidden one.
    record Card(int def, int power, int armor, int statuses, int side, Zone zone, int index) {
    }

    /// A hand card played onto `row` at `index`, or a special (`row` empty, `index` `-1`).
    record Played(Card card, Row row, int index) implements ActionKey {
    }

    /// The Order of a board unit.
    record Ordered(Card card) implements ActionKey {
    }

    /// An answer to a choice: cards for a target question, the raw options otherwise.
    record Chosen(List<Object> picks) implements ActionKey {
    }

    /// An action that names no card: pass, end of turn, the leader ability.
    record Plain(Action action) implements ActionKey {
    }

    /// The key of `action`, legal for `actor` in `state`.
    static ActionKey of(GameState state, int actor, Action action) {
        return switch (action) {
            case PlayCard(int id, Row row, int index) -> new Played(card(state, actor, id), row, index);
            case PlaySpecial(int id) -> new Played(card(state, actor, id), null, -1);
            case UseOrder(int id) -> new Ordered(card(state, actor, id));
            case Choose(var selection) -> {
                boolean targets = state.pendingChoice().map(PendingChoice::kind).orElse(null) == ChoiceKind.TARGET;
                var picks = new ArrayList<Object>(selection.size());
                for (int option : selection) {
                    picks.add(targets && option >= 0 && option < state.instanceCount() ? card(state, actor, option)
                            : option);
                }
                yield new Chosen(picks);
            }
            default -> new Plain(action);
        };
    }

    private static Card card(GameState state, int actor, int id) {
        var zone = state.zoneOf(id);
        int side = state.sideOf(id);
        if (side != actor && (zone == Zone.HAND || zone == Zone.DECK)) {
            return new Card(-1, 0, 0, 0, side, zone, -1);
        }
        int index = zone.isRow() ? state.indexOf(id) : -1;
        return new Card(state.def(id).id(), state.power(id), state.armor(id), state.statuses(id), side, zone, index);
    }
}
