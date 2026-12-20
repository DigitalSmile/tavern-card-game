package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Riposte: when the player takes the tallest unit, her next play retakes it if any card can" (Matilda
/// Vermentino, ADR 0105): while the tallest unit on the board is the player's, her card is a unit taller
/// than it, if she holds one (its power as it is in hand: what the rule can see without playing it).
public record Riposte() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int theirs = Plays.tallest(state, opponent(me));
        if (theirs <= Plays.tallest(state, me)) {
            return legal;
        }
        boolean retakes = legal.stream().anyMatch(action -> action instanceof PlayCard(int id, var _, int _)
                && state.power(id) > theirs);
        return retakes ? Plays.onlyCards(legal, id -> state.def(id).type().isBoardCard() && state.power(id) > theirs)
                : legal;
    }
}
