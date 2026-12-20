package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "After winning Round 1 always bleeds Round 2" (Longlocks, ADR 0116): in round 2, having won round 1
/// (one round win of his, none of the opponent's), no pass while the opponent still plays.
public record BleedAfterWinning() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int enemy = opponent(me);
        boolean bleeds = state.round() == 2 && state.roundWins(me) == 1 && state.roundWins(enemy) == 0
                && !state.hasPassed(enemy);
        return bleeds ? Plays.without(legal, Plays::isPass) : legal;
    }
}
