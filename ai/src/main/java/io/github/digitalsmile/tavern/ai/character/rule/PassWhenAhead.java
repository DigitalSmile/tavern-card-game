package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Passes whenever he leads" (Simun Brambling, ADR 0116): while his score is above the opponent's,
/// whether or not the opponent has passed, he passes.
public record PassWhenAhead() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return Plays.margin(state, me) > 0 ? Plays.passOnly(legal) : legal;
    }
}
