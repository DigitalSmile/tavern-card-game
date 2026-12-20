package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.List;

/// "Never shows his win condition before Round 3" (Albert Vegelbud): tier 1 reads the win condition
/// as the gold of the most provisions in his hand, which stays there before round `round`.
///
/// @param round the first round the card may be played in
public record HoldBestGoldUntil(int round) implements SignatureRule {

    public HoldBestGoldUntil {
        if (round < 2) {
            throw new IllegalArgumentException("a round from 2 on: " + round);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.round() >= round) {
            return legal;
        }
        int best = -1;
        for (int id : state.cards(me, Zone.HAND)) {
            if (Plays.isGold(state, id) && state.def(id).provision() > best) {
                best = state.def(id).provision();
            }
        }
        int top = best;
        return top < 0 ? legal
                : Plays.withoutCards(legal, id -> Plays.isGold(state, id) && state.def(id).provision() == top);
    }
}
