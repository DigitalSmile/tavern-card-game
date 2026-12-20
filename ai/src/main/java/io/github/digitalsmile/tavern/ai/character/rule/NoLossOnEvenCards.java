package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Never loses Round 1 on even cards" (Count Tybalt): in round `round`, holding at least as many
/// cards as the opponent, no pass unless ahead.
///
/// @param round the round the rule holds in
public record NoLossOnEvenCards(int round) implements SignatureRule {

    public NoLossOnEvenCards {
        if (round < 1) {
            throw new IllegalArgumentException("a round from 1 on: " + round);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        boolean even = Plays.hand(state, me) >= Plays.hand(state, opponent(me));
        return state.round() == round && even && Plays.margin(state, me) <= 0
                ? Plays.without(legal, Plays::isPass) : legal;
    }
}
