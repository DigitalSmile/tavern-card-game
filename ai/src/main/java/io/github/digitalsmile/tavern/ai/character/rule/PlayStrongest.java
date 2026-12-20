package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Always plays his highest-power card" (Dodger, ADR 0116): every card he plays is a hand card of the
/// highest power among those he can play ([OpenWithStrongest] does it for the first card of a round
/// only). Power is the card's as it is in hand; other actions, a pass among them, stay.
public record PlayStrongest() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var strongest = Plays.best(legal, state::power);
        return strongest.isEmpty() ? legal : Plays.withoutCards(legal, id -> state.power(id) < strongest.getAsInt());
    }
}
