package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Showman: prefers the biggest single play to the best one" (Valgard, ADR 0116): the biggest play
/// is read as the hand card of the most provisions, so his card plays are those of the most
/// provisions among the cards he can play. Passing, orders and the leader ability stay.
public record BiggestPlay() implements FlawRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var top = Plays.best(legal, id -> state.def(id).provision());
        if (top.isEmpty()) {
            return legal;
        }
        int biggest = top.getAsInt();
        return Plays.withoutCards(legal, id -> state.def(id).provision() < biggest);
    }
}
