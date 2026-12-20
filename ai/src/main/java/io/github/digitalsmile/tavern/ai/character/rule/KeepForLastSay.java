package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Keeps one trigger for last say" (Eustace, ADR 0116): while the opponent has not passed, his last
/// trigger card in hand (one that sets off an allied Deathwish, [CardClass#TRIGGER]) stays there, unless
/// it is the only card he can play.
///
/// @param classes what the cards do; with none it lets everything through
public record KeepForLastSay(CardClasses classes) implements SignatureRule {

    public KeepForLastSay {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.hasPassed(opponent(me))
                || MonstersPlays.inHand(state, me, id -> classes.is(state.def(id), CardClass.TRIGGER)) != 1) {
            return legal;
        }
        return Plays.withoutCardsIfAnyLeft(legal, id -> classes.is(state.def(id), CardClass.TRIGGER));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new KeepForLastSay(value);
    }
}
