package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Opens every Round with his highest-tempo card" (Thirteen): the first card of a round is a hand
/// card of the highest power. Tier 1 reads tempo as power; other actions, a pass among them, stay.
public record OpenWithStrongest() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.playsThisRound(me) > 0) {
            return legal;
        }
        var strongest = Plays.best(legal, state::power);
        return strongest.isEmpty() ? legal : Plays.withoutCards(legal, id -> state.power(id) < strongest.getAsInt());
    }
}
