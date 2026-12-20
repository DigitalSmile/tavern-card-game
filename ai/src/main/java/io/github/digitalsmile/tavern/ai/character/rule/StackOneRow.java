package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.HashSet;
import java.util.List;

/// "Row hazard masked; stacks one row" (Haddy of Midcopse, ADR 0116): his units go to his row that
/// already holds more of his units, both rows staying open while they hold as many. A unit that cannot
/// be played to that row keeps its other placements.
public record StackOneRow() implements FlawRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int melee = MonstersPlays.unitsOn(state, me, Zone.MELEE);
        int ranged = MonstersPlays.unitsOn(state, me, Zone.RANGED);
        if (melee == ranged) {
            return legal;
        }
        var stacked = melee > ranged ? Row.MELEE : Row.RANGED;
        var fits = new HashSet<Integer>();
        for (var action : legal) {
            if (action instanceof PlayCard(int id, Row row, int _) && row == stacked
                    && state.def(id).type() == CardType.UNIT) {
                fits.add(id);
            }
        }
        return Plays.without(legal, action -> action instanceof PlayCard(int id, Row row, int _) && row != stacked
                && fits.contains(id));
    }
}
