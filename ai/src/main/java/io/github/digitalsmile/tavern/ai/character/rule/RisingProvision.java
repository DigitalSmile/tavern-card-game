package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Plays cards in rising provision order" (Liam de Coronata): only the cheapest playable hand cards.
public record RisingProvision() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var cheapest = Plays.best(legal, id -> -state.def(id).provision());
        return cheapest.isEmpty() ? legal
                : Plays.withoutCards(legal, id -> -state.def(id).provision() < cheapest.getAsInt());
    }
}
