package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Greed: waits for a better seize target, may never fire" (Irina Renarde, ADR 0105): her cards with
/// `keyword` stay in hand until an enemy unit of `power` or more stands on the board.
///
/// @param keyword the dump's keyword of the cards that wait (`seize`)
/// @param power   the least power a target must have
public record WaitForTarget(String keyword, int power) implements FlawRule {

    public WaitForTarget {
        Objects.requireNonNull(keyword, "keyword");
        if (power < 1) {
            throw new IllegalArgumentException("a target of positive power: " + power);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (Plays.tallest(state, opponent(me)) >= power) {
            return legal;
        }
        return Plays.withoutCards(legal, id -> state.def(id).keywords().contains(keyword));
    }
}
