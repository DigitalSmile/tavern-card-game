package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Never plays a gold in Round 1" (Bernard Tulle): no gold card from the hand in round `round`.
///
/// @param round the round the rule holds in
public record NoGoldIn(int round) implements SignatureRule {

    public NoGoldIn {
        if (round < 1) {
            throw new IllegalArgumentException("a round from 1 on: " + round);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return state.round() == round ? Plays.withoutCards(legal, id -> Plays.isGold(state, id)) : legal;
    }
}
