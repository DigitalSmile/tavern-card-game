package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.List;
import java.util.Objects;

/// "Keeps one answer for the final Round" (Shakeslock, ADR 0105): before the round that may decide
/// the match, his last removal card in hand stays there.
///
/// @param classes what the cards do; with none it lets everything through
public record KeepAnswer(CardClasses classes) implements SignatureRule {

    public KeepAnswer {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (Plays.finalRound(state)) {
            return legal;
        }
        int answers = 0;
        for (int id : state.cards(me, Zone.HAND)) {
            answers += classes.is(state.def(id), CardClass.REMOVAL) ? 1 : 0;
        }
        return answers == 1 ? Plays.withoutCards(legal, id -> classes.is(state.def(id), CardClass.REMOVAL)) : legal;
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new KeepAnswer(value);
    }
}
