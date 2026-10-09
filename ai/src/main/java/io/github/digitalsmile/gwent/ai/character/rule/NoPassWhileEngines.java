package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// "Never passes first while her engines still tick" (Corinne Tilly, ADR 0116): while the opponent has
/// not passed and an unlocked engine unit ([CardClass#ENGINE]) stands on her rows, no pass.
///
/// @param classes what the cards do; with none it lets everything through
public record NoPassWhileEngines(CardClasses classes) implements SignatureRule {

    public NoPassWhileEngines {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.hasPassed(opponent(me))) {
            return legal;
        }
        boolean ticking = !Plays.units(state, me, id -> classes.is(state.def(id), CardClass.ENGINE)
                && !state.hasStatus(id, Status.LOCK)).isEmpty();
        return ticking ? Plays.without(legal, Plays::isPass) : legal;
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new NoPassWhileEngines(value);
    }
}
