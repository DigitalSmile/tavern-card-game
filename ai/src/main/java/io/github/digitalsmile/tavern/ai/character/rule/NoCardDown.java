package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Never goes down a card voluntarily" (Vimme Vivaldi, ADR 0116): once the opponent has passed, every
/// card he plays would leave him a card behind, so he passes too, unless the round may decide the match.
public record NoCardDown() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return state.hasPassed(opponent(me)) && !Plays.finalRound(state) ? Plays.passOnly(legal) : legal;
    }
}
