package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Never passes a Round with a playable trap in hand" (Cedric, ADR 0116): no pass while he can play a
/// hand card of `category`.
///
/// @param category the dump's category of the cards he will not pass on (`Trap`)
public record NoPassHolding(String category) implements SignatureRule {

    public NoPassHolding {
        Objects.requireNonNull(category, "category");
        if (category.isBlank()) {
            throw new IllegalArgumentException("a category to hold");
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return Plays.plays(legal, id -> state.hasCategory(id, category)) ? Plays.without(legal, Plays::isPass) : legal;
    }
}
