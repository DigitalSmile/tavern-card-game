package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Protects everything; spends shields on low-value units" (Joachim von Gratz, ADR 0105): his heal
/// or shield goes to the weakest ally it may pick.
///
/// @param classes what the cards do; with none it lets everything through
public record ProtectLowest(CardClasses classes) implements FlawRule {

    public ProtectLowest {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int lowest = Integer.MAX_VALUE;
        for (var action : legal) {
            if (action instanceof Choose(var picks)) {
                for (int id : picks) {
                    if (id >= 0 && id < state.instanceCount() && state.sideOf(id) == me) {
                        lowest = Math.min(lowest, state.power(id));
                    }
                }
            }
        }
        int weakest = lowest;
        return Plays.targets(state, me, legal, id -> classes.is(state.def(id), CardClass.PROTECT),
                id -> state.sideOf(id) == me && state.power(id) == weakest);
    }

    @Override
    public FlawRule knowing(CardClasses value) {
        return new ProtectLowest(value);
    }
}
