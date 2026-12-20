package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Set;

/// "Grudge: targets the player card that beat him last time, even when a better target exists" (Albert
/// Vegelbud, ADR 0105): when one of his cards picks an enemy, and one of `cards` (the Dossier's
/// `engine-list`, the player's cards that scored most) can be picked, he picks it.
///
/// @param cards the card ids he holds a grudge against; none before he has met the player
public record Grudge(Set<Integer> cards) implements FlawRule {

    public Grudge {
        cards = Set.copyOf(cards);
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (cards.isEmpty()) {
            return legal;
        }
        return Plays.targets(state, me, legal, _ -> true,
                id -> state.sideOf(id) != me && cards.contains(state.def(id).id()));
    }
}
