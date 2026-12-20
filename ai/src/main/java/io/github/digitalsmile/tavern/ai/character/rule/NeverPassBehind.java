package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Never passes while behind and holding a card" (Folan), "Never concedes Round 1" (Jorulf the
/// Wolverine) and the Flaw "Chases lost Rounds" (Jonas), ADR 0116: in round `round` (every round for
/// 0), while his score is below the opponent's and he holds a card, no pass. The same filter is a
/// Signature rule for the first two and a Flaw rule for Jonas.
///
/// @param round the round the rule holds in; 0 for every round
public record NeverPassBehind(int round) implements SignatureRule, FlawRule {

    public NeverPassBehind {
        if (round < 0) {
            throw new IllegalArgumentException("a round from 1 on, or 0 for every round: " + round);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if ((round != 0 && state.round() != round) || Plays.margin(state, me) >= 0 || Plays.hand(state, me) == 0) {
            return legal;
        }
        var kept = Plays.without(legal, Plays::isPass);
        return kept.isEmpty() ? legal : kept;
    }

    @Override
    public NeverPassBehind knowing(CardClasses classes) {
        return this;
    }
}
