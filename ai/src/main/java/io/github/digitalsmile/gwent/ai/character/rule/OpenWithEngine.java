package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Opens every Round with an engine" (Willis, ADR 0116): before his first card of a round, his card
/// is an engine if he can play one, and the pass waits for it.
///
/// @param classes what the cards do; with none it lets everything through
public record OpenWithEngine(CardClasses classes) implements SignatureRule {

    public OpenWithEngine {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.playsThisRound(me) > 0 || !Plays.plays(legal, id -> classes.is(state.def(id), CardClass.ENGINE))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> classes.is(state.def(id), CardClass.ENGINE));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new OpenWithEngine(value);
    }
}
