package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Consumes the largest legal target every time" (Vetala, ADR 0116): at a target question of his own
/// card or Order with the dump's keyword `consume`, he picks one of the options of the highest power.
public record ConsumeLargest() implements SignatureRule {

    /// The dump's keyword of a card that eats a unit.
    private static final String CONSUME = "consume";

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int largest = Integer.MIN_VALUE;
        for (var action : legal) {
            if (action instanceof Choose(var picks)) {
                for (int id : picks) {
                    if (id >= 0 && id < state.instanceCount()) {
                        largest = Math.max(largest, state.power(id));
                    }
                }
            }
        }
        int wanted = largest;
        return Plays.targets(state, me, legal, id -> state.def(id).keywords().contains(CONSUME),
                id -> state.power(id) == wanted);
    }
}
