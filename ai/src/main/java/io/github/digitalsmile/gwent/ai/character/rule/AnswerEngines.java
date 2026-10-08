package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// "Answers an engine on his next turn if he holds removal" (Adam Pangratt, ADR 0105): while an enemy
/// engine stands unlocked and he can play removal, his card is removal, and its target an engine.
///
/// @param classes what the cards do; with none it lets everything through
public record AnswerEngines(CardClasses classes) implements SignatureRule {

    public AnswerEngines {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int opp = opponent(me);
        var engines = Plays.units(state, opp, id -> classes.is(state.def(id), CardClass.ENGINE)
                && !state.hasStatus(id, Status.LOCK));
        if (state.pendingChoice().isPresent()) {
            return Plays.targets(state, me, legal, id -> classes.is(state.def(id), CardClass.REMOVAL), engines::contains);
        }
        if (engines.isEmpty() || !Plays.plays(legal, id -> classes.is(state.def(id), CardClass.REMOVAL))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> classes.is(state.def(id), CardClass.REMOVAL));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new AnswerEngines(value);
    }
}
