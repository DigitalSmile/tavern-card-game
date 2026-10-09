package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Always wounds his own unit before a payoff" (Valgard, ADR 0116): while no unit of his is below
/// its base power and he can play a card that damages his own units ([CardClass#WOUND]), his card is
/// one; orders, the leader ability and the end of the turn stay, the pass does not.
///
/// @param classes what the cards do; with none it lets everything through
public record WoundBeforePayoff(CardClasses classes) implements SignatureRule {

    public WoundBeforePayoff {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (!Plays.plays(legal, id -> classes.is(state.def(id), CardClass.WOUND))
                || !Plays.units(state, me, id -> state.power(id) < state.basePower(id)).isEmpty()) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> classes.is(state.def(id), CardClass.WOUND));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new WoundBeforePayoff(value);
    }
}
