package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// "No leader ability before she has seen one of the player's golds" (Irina Renarde): a gold of the
/// opponent's must have been on the board, in a graveyard or banished.
public record NoLeaderBeforeTheirGold() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return Plays.goldShown(state, opponent(me)) ? legal : Plays.without(legal, Plays::isLeader);
    }
}
