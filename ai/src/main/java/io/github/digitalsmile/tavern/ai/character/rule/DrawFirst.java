package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Plays every draw and hand-fixing effect before scoring" (Happen, ADR 0105): while she can play a
/// card that draws or fixes the hand, her card is one.
///
/// @param classes what the cards do; with none it lets everything through
public record DrawFirst(CardClasses classes) implements SignatureRule {

    public DrawFirst {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (!Plays.plays(legal, id -> classes.is(state.def(id), CardClass.DRAW))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> classes.is(state.def(id), CardClass.DRAW));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new DrawFirst(value);
    }
}
