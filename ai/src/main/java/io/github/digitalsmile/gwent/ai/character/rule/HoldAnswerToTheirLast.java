package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.card.CardClass;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// "Holds one answer until the player's last card is played" (Abigail, ADR 0116): while the opponent
/// holds a card and has not passed, her last removal card in hand ([CardClass#REMOVAL]) stays there.
///
/// @param classes what the cards do; with none it lets everything through
public record HoldAnswerToTheirLast(CardClasses classes) implements SignatureRule {

    public HoldAnswerToTheirLast {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int enemy = opponent(me);
        if (state.hasPassed(enemy) || Plays.hand(state, enemy) == 0
                || MonstersPlays.inHand(state, me, id -> classes.is(state.def(id), CardClass.REMOVAL)) != 1) {
            return legal;
        }
        return Plays.withoutCards(legal, id -> classes.is(state.def(id), CardClass.REMOVAL));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new HoldAnswerToTheirLast(value);
    }
}
