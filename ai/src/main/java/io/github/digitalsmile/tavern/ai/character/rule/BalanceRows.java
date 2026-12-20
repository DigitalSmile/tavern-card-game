package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.HashSet;
import java.util.List;

/// "Plays to the row with fewer units, for balance" (Elihal, ADR 0116): a unit he plays from his hand
/// goes to his row with fewer units, and so does a unit he places from elsewhere (the engine's row
/// question). Either row while they hold as many units, or when the card cannot go to the emptier one.
public record BalanceRows() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var fuller = ScoiataelPlays.fullest(state, me);
        if (fuller.isEmpty()) {
            return legal;
        }
        Row emptier = fuller.get().other();
        var choice = state.pendingChoice();
        if (choice.isPresent()) {
            if (choice.get().player() != me || !choice.get().placement()) {
                return legal;
            }
            var kept = legal.stream().filter(action -> !(action instanceof Choose(var picks))
                    || picks.stream().allMatch(row -> row == emptier.ordinal())).toList();
            return kept.stream().anyMatch(action -> action instanceof Choose) ? kept : legal;
        }
        var balancing = new HashSet<Integer>();
        for (var action : legal) {
            if (action instanceof PlayCard(int id, Row row, int _) && row == emptier) {
                balancing.add(id);
            }
        }
        return Plays.without(legal, action -> action instanceof PlayCard(int id, Row row, int _) && row != emptier
                && state.def(id).type() == CardType.UNIT && balancing.contains(id));
    }
}
