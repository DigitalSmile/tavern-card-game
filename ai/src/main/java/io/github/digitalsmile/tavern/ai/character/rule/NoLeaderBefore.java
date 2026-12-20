package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// The leader ability waits for round `round` (Stjepan, Patricia Vegelbud); with `unlessLosing`, not
/// while losing this round would lose the match (Raymond Maarloeve).
///
/// @param round        the first round the leader ability may be used in
/// @param unlessLosing whether the rule gives way when the opponent is one round win from the match
public record NoLeaderBefore(int round, boolean unlessLosing) implements SignatureRule {

    public NoLeaderBefore {
        if (round < 2) {
            throw new IllegalArgumentException("a round from 2 on: " + round);
        }
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        boolean early = state.round() < round;
        boolean losing = unlessLosing && state.roundWins(opponent(me)) == state.rules().roundsToWin() - 1;
        return early && !losing ? Plays.without(legal, Plays::isLeader) : legal;
    }
}
