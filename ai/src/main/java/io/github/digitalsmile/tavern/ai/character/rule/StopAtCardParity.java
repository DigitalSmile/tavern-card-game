package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Never bleeds past card parity" (Velerad): up a round, while the opponent still plays, he passes
/// once he holds no more cards than they do.
public record StopAtCardParity() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int opp = opponent(me);
        boolean bleeding = state.roundWins(me) > state.roundWins(opp) && !state.hasPassed(opp);
        return bleeding && Plays.hand(state, me) <= Plays.hand(state, opp) ? Plays.passOnly(legal) : legal;
    }
}
