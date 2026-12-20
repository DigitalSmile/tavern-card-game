package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Never further ahead than her safety margin" (Salma, ADR 0116): in any round, while the opponent
/// still plays, a lead of `margin` points or more is banked (she passes). Her Dossier moves the margin
/// to the player's largest burst and two, never below the Profile's.
///
/// @param margin the lead in points at which she passes
public record PassAtMargin(int margin) implements SignatureRule {

    public PassAtMargin {
        if (margin < 1) {
            throw new IllegalArgumentException("a margin from 1 on: " + margin);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        boolean safe = !state.hasPassed(opponent(me)) && Plays.margin(state, me) >= margin;
        return safe ? Plays.passOnly(legal) : legal;
    }
}
