package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "After winning Round 1, bleeds exactly to the player's recorded pass point, then stops" (Cecil
/// Burdon, ADR 0116): in round 2, having won round 1 while the opponent won none, and while they still
/// play, he plays on as long as they hold more than `cards` cards and passes once they hold no more. The
/// Dossier's `pass-point` moves `cards` to the player's mean hand at their round 2 pass.
///
/// @param cards the opponent's hand size he bleeds them down to
public record BleedToPassPoint(int cards) implements SignatureRule {

    public BleedToPassPoint {
        if (cards < 0) {
            throw new IllegalArgumentException("a hand size from 0: " + cards);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int opp = opponent(me);
        if (state.round() != 2 || state.roundWins(me) != 1 || state.roundWins(opp) != 0 || state.hasPassed(opp)) {
            return legal;
        }
        return Plays.hand(state, opp) > cards ? Plays.without(legal, Plays::isPass) : Plays.passOnly(legal);
    }
}
