package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Never dry-passes; contests every Round 1" (Tobias Hoffman): no pass before a card of his in the
/// round.
public record NeverDryPass() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return state.playsThisRound(me) == 0 ? Plays.without(legal, Plays::isPass) : legal;
    }
}
