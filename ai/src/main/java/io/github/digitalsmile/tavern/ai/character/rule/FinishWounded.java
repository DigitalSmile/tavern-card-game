package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Finishes a wounded unit whenever her damage reaches it" (Sjusta, ADR 0116): at a target question
/// of her own removal card or its Order (the question's source is the card), when a damaged enemy
/// unit (below its base power) is offered she picks one, the lowest in power of those offered: the one
/// her damage most likely finishes.
///
/// @param classes what the cards do; with none it lets everything through
public record FinishWounded(CardClasses classes) implements SignatureRule {

    public FinishWounded {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.pendingChoice().isEmpty()) {
            return legal;
        }
        int lowest = Integer.MAX_VALUE;
        for (var action : legal) {
            if (action instanceof Choose(var picks)) {
                for (int id : picks) {
                    if (wounded(state, me, id)) {
                        lowest = Math.min(lowest, state.power(id));
                    }
                }
            }
        }
        if (lowest == Integer.MAX_VALUE) {
            return legal;
        }
        int weakest = lowest;
        return Plays.targets(state, me, legal, id -> classes.is(state.def(id), CardClass.REMOVAL),
                id -> wounded(state, me, id) && state.power(id) == weakest);
    }

    /// Whether `id` is a damaged enemy unit on the board.
    private static boolean wounded(GameState state, int me, int id) {
        return id >= 0 && id < state.instanceCount() && state.sideOf(id) != me && state.zoneOf(id).isRow()
                && state.power(id) < state.basePower(id);
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new FinishWounded(value);
    }
}
