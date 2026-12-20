package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Never concedes a Round he has put a gold into" (Aryan La Valette): with a gold unit of his on his
/// rows, no pass while behind.
public record NoConcedeAfterGold() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return Plays.margin(state, me) < 0 && Plays.goldOnBoard(state, me) ? Plays.without(legal, Plays::isPass) : legal;
    }
}
