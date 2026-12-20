package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.List;
import java.util.Objects;

/// "Ritual order: her engines come down in a fixed sequence" (Abigail, ADR 0116): of her engine hand
/// cards ([CardClass#ENGINE]) only the next of the sequence may be played: the one of the fewest
/// provisions, then of the lowest card id (its copies alike). Her other cards stay.
///
/// @param classes what the cards do; with none it lets everything through
public record EngineOrder(CardClasses classes) implements FlawRule {

    public EngineOrder {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int next = -1;
        for (int id : state.cards(me, Zone.HAND)) {
            var def = state.def(id);
            if (classes.is(def, CardClass.ENGINE) && (next < 0 || def.provision() < state.def(next).provision()
                    || def.provision() == state.def(next).provision() && def.id() < state.def(next).id())) {
                next = id;
            }
        }
        if (next < 0) {
            return legal;
        }
        int card = state.def(next).id();
        return Plays.withoutCards(legal, id -> classes.is(state.def(id), CardClass.ENGINE)
                && state.def(id).id() != card);
    }

    @Override
    public FlawRule knowing(CardClasses value) {
        return new EngineOrder(value);
    }
}
