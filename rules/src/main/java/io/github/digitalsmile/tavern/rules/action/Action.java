package io.github.digitalsmile.tavern.rules.action;

import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.List;
import java.util.Objects;

/// Everything a player can do (plan section 4.1). Human input and AI use this same API:
/// `Engine.legalActions(state)` lists the legal ones for the active player, and
/// `Engine.apply(state, action)` executes one. Actions carry no player: they always belong to
/// `GameState.activePlayer()`.
///
/// A turn is: any number of [UseOrder] and [UseLeader], then one [PlayCard] or [PlaySpecial]
/// (more orders may follow, then [EndTurn]; the turn ends by itself when no order is usable), or
/// [Pass]. While a choice is pending, [Choose] is the only legal action.
public sealed interface Action {

    /// Mulligan phase: return the hand card `instanceId` to the deck and draw a replacement.
    record Mulligan(int instanceId) implements Action {
    }

    /// Mulligan phase: keep the hand and give up the remaining mulligans.
    record EndMulligan() implements Action {
    }

    /// Turn: play the hand unit or artifact `instanceId` onto `row` at position `index` (`0` =
    /// leftmost, the row size = rightmost). The row is on the own side, or on the opponent's for a
    /// disloyal card.
    record PlayCard(int instanceId, Row row, int index) implements Action {

        public PlayCard {
            Objects.requireNonNull(row, "row");
        }
    }

    /// Turn: play the special card `instanceId` from the hand; it goes to the graveyard and its
    /// effect resolves.
    record PlaySpecial(int instanceId) implements Action {
    }

    /// Turn: pass for the rest of the round (only before a card was played this turn).
    record Pass() implements Action {
    }

    /// End the turn after playing a card while an order is still usable.
    record EndTurn() implements Action {
    }

    /// Activate the Order ability of the own board unit `instanceId`.
    record UseOrder(int instanceId) implements Action {
    }

    /// Use the leader ability: spends a charge and resolves its order.
    record UseLeader() implements Action {
    }

    /// Answer the pending choice with the selected option (usually an instance id); exactly one.
    record Choose(List<Integer> selection) implements Action {

        public Choose {
            selection = List.copyOf(selection);
        }
    }
}
