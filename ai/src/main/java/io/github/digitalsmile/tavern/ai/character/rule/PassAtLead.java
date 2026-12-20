package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Passes Round 1 the moment his lead passes his threshold" (Renuald aep Matsen): in round `round`,
/// while the opponent still plays, a lead above `lead` is banked. The threshold is the Profile's; a
/// Character that remembers the player's `max-burst` raises it to that burst (ADR 0100).
///
/// @param round the round the rule holds in
/// @param lead  the lead in points above which he passes
public record PassAtLead(int round, int lead) implements SignatureRule {

    public PassAtLead {
        if (round < 1 || lead < 0) {
            throw new IllegalArgumentException("a round from 1 on and a lead from 0: " + round + ", " + lead);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        boolean ahead = state.round() == round && !state.hasPassed(opponent(me)) && Plays.margin(state, me) > lead;
        return ahead ? Plays.passOnly(legal) : legal;
    }
}
