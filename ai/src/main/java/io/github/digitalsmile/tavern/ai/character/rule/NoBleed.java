package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Never bleeds Round 2" (Fergus Graem, ADR 0116): in round 2, having won round 1 while the opponent
/// won none, he passes while they still play. Once they have passed, playing on is no bleed: the round
/// would take the match.
public record NoBleed() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int opp = opponent(me);
        boolean up = state.round() == 2 && state.roundWins(me) == 1 && state.roundWins(opp) == 0;
        return up && !state.hasPassed(opp) ? Plays.passOnly(legal) : legal;
    }
}
