package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// "Passes as soon as he leads after the player has passed" (Aldert Geert).
public record PassWhenAheadAfterTheirPass() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return state.hasPassed(opponent(me)) && Plays.margin(state, me) > 0 ? Plays.passOnly(legal) : legal;
    }
}
