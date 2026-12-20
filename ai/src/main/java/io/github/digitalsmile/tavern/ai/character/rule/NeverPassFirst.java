package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Never passes first in Round 1" (Zyvik): in round `round`, no pass while the opponent still plays.
///
/// @param round the round the rule holds in
public record NeverPassFirst(int round) implements SignatureRule {

    public NeverPassFirst {
        if (round < 1) {
            throw new IllegalArgumentException("a round from 1 on: " + round);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return state.round() == round && !state.hasPassed(opponent(me)) ? Plays.without(legal, Plays::isPass) : legal;
    }
}
