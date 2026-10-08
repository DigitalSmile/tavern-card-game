package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "Heals or shields a damaged ally before any other play" (Joachim von Gratz, ADR 0105): while a
/// unit of his is below its base power, his card heals or shields if he has one, and its target is a
/// damaged ally.
///
/// @param classes what the cards do; with none it lets everything through
public record ProtectFirst(CardClasses classes) implements SignatureRule {

    public ProtectFirst {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var damaged = Plays.units(state, me, id -> state.power(id) < state.def(id).power());
        if (state.pendingChoice().isPresent()) {
            return Plays.targets(state, me, legal, id -> classes.is(state.def(id), CardClass.PROTECT), damaged::contains);
        }
        if (damaged.isEmpty() || !Plays.plays(legal, id -> classes.is(state.def(id), CardClass.PROTECT))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> classes.is(state.def(id), CardClass.PROTECT));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new ProtectFirst(value);
    }
}
