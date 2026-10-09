package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// "Answers damage with damage on his next play" (Finneas, ADR 0116): the engine keeps no record of who
/// hit whom last, so the rule reads the damage standing on the board: while more of his units are below
/// their base power than the opponent's, his card is removal if he can play one.
///
/// @param classes what the cards do; with none it lets everything through
public record AnswerDamage(CardClasses classes) implements SignatureRule {

    public AnswerDamage {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.pendingChoice().isPresent() || damaged(state, me) <= damaged(state, opponent(me))
                || !Plays.plays(legal, id -> classes.is(state.def(id), CardClass.REMOVAL))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> classes.is(state.def(id), CardClass.REMOVAL));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new AnswerDamage(value);
    }

    private static int damaged(GameState state, int side) {
        return Plays.units(state, side, id -> state.power(id) < state.basePower(id)).size();
    }
}
