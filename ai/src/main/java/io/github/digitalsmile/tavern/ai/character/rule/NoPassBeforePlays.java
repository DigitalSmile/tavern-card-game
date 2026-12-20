package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

/// "Never passes before playing three cards in a Round" (Vaska, ADR 0116): no pass while he has played
/// fewer than `cards` cards in the round ([GameState#playsThisRound]).
///
/// @param cards the cards he plays in a round before he may pass
public record NoPassBeforePlays(int cards) implements SignatureRule {

    public NoPassBeforePlays {
        if (cards < 1) {
            throw new IllegalArgumentException("at least one card: " + cards);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return state.playsThisRound(me) < cards ? Plays.without(legal, Plays::isPass) : legal;
    }
}
