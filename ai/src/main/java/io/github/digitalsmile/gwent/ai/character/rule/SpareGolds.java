package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Never discards or sacrifices a gold" (Josta, ADR 0116): at a target question of her own card that
/// discards or consumes (its keywords `discard`, `consume`) or removes (a removal card, which may also
/// pick her own units or her graveyard's), her own gold cards, in hand, on the board or in the
/// graveyard, are not picked when another answer is offered.
///
/// @param classes what the cards do; with none only the keywords count
public record SpareGolds(CardClasses classes) implements SignatureRule {

    private static final List<String> SPENDING = List.of("discard", "consume");

    public SpareGolds {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.pendingChoice().isEmpty()) {
            return legal;
        }
        return Plays.targets(state, me, legal, id -> spends(state, id),
                id -> state.owner(id) != me || !Plays.isGold(state, id));
    }

    private boolean spends(GameState state, int id) {
        var def = state.def(id);
        return SPENDING.stream().anyMatch(def.keywords()::contains) || classes.is(def, CardClass.REMOVAL);
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new SpareGolds(value);
    }
}
