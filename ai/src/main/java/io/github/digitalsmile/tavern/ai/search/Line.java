package io.github.digitalsmile.tavern.ai.search;

import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.ArrayList;
import java.util.List;

/// One line of play found by the [TurnSearch]: the actions from the searched state to the end
/// of the turn (or to where the search stopped) and what that end is worth.
///
/// @param actions actions in order; may include the opponent's answers to choices
/// @param value   evaluation of the end position for the searching player
/// @param margin  the searching player's score minus the opponent's at the end; if the line
///                ended the round, the final scores of that round
public record Line(List<Action> actions, double value, int margin) {

    public Line {
        actions = List.copyOf(actions);
        if (actions.isEmpty()) {
            throw new IllegalArgumentException("a line has at least one action");
        }
    }

    /// The action to take now.
    public Action first() {
        return actions.getFirst();
    }

    /// This line with `action` in front.
    Line after(Action action) {
        var longer = new ArrayList<Action>(actions.size() + 1);
        longer.add(action);
        longer.addAll(actions);
        return new Line(longer, value, margin);
    }
}
