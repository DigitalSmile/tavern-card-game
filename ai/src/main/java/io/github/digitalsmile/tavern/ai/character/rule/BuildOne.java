package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Stubborn: keeps building one armored unit" (Cecil Burdon, ADR 0116): when his boost, or his card
/// or Order that gives armor (keyword `armor`), asks for a target, an ally it picks is his unit with the
/// most armor, the highest power among those; enemy picks stay open.
///
/// @param classes what the cards do; with none, only the armor cards build
public record BuildOne(CardClasses classes) implements FlawRule {

    /// The dump's keyword of a card that gives or reads armor.
    static final String ARMOR = "armor";

    public BuildOne {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.pendingChoice().isEmpty()) {
            return legal;
        }
        int best = -1;
        for (var action : legal) {
            if (action instanceof Choose(var picks)) {
                for (int id : picks) {
                    if (id >= 0 && id < state.instanceCount() && state.sideOf(id) == me
                            && (best < 0 || above(state, id, best))) {
                        best = id;
                    }
                }
            }
        }
        if (best < 0) {
            return legal;
        }
        int built = best;
        return Plays.targets(state, me, legal, id -> classes.is(state.def(id), CardClass.BOOST)
                        || state.def(id).keywords().contains(ARMOR),
                id -> state.sideOf(id) != me || (state.armor(id) == state.armor(built)
                        && state.power(id) == state.power(built)));
    }

    @Override
    public FlawRule knowing(CardClasses value) {
        return new BuildOne(value);
    }

    /// Whether `id` has more armor than `other`, or as much and more power.
    private static boolean above(GameState state, int id, int other) {
        return state.armor(id) > state.armor(other)
                || state.armor(id) == state.armor(other) && state.power(id) > state.power(other);
    }
}
