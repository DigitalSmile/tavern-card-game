package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// "With a Grace unit on the board, his boost comes before any other play" (Patrick de Weyze, ADR
/// 0105): while a unit of his with Grace has not reached one yet, his card is a boost if he has one,
/// and its target that unit.
///
/// @param classes what the cards do; with none it lets everything through
public record BoostGraceFirst(CardClasses classes) implements SignatureRule {

    /// The dump's keyword of a Grace card.
    static final String GRACE = "grace";

    public BoostGraceFirst {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var waiting = Plays.units(state, me, id -> state.def(id).keywords().contains(GRACE) && state.marks(id) == 0);
        if (state.pendingChoice().isPresent()) {
            return Plays.targets(state, me, legal, id -> classes.is(state.def(id), CardClass.BOOST), waiting::contains);
        }
        if (waiting.isEmpty() || !Plays.plays(legal, id -> classes.is(state.def(id), CardClass.BOOST))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> classes.is(state.def(id), CardClass.BOOST));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new BoostGraceFirst(value);
    }
}
