package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "His first play of a Round is never his strongest available" (Filibert Fourfingers): the first
/// card of a round is not one of the highest power, unless all are.
public record NotStrongestFirst() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.playsThisRound(me) > 0) {
            return legal;
        }
        var strongest = Plays.best(legal, state::power);
        return strongest.isEmpty() ? legal
                : Plays.withoutCardsIfAnyLeft(legal, id -> state.power(id) == strongest.getAsInt());
    }
}
