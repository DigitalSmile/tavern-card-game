package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Never uses removal proactively" (Otto Bamber, ADR 0116): his removal cards stay in hand unless the
/// opponent leads on the board. The Orders of his units on the board are no cards and stay.
///
/// @param classes what the cards do; with none it lets everything through
public record ReactiveRemoval(CardClasses classes) implements FlawRule {

    public ReactiveRemoval {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        return Plays.margin(state, me) < 0 ? legal
                : Plays.withoutCards(legal, id -> classes.is(state.def(id), CardClass.REMOVAL));
    }

    @Override
    public FlawRule knowing(CardClasses value) {
        return new ReactiveRemoval(value);
    }
}
