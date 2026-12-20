package io.github.digitalsmile.tavern.host.replay;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// One Seat of a recorded Match played back (ADR 0179): it answers with the replay's next action. It counts
/// the actions applied as it hears them, so asking it twice for one turn gives the same answer, and the two
/// Seats keep in step without sharing anything. Put one in a [CharacterOccupant] in each Seat of a host
/// started from the replay's setup, and the Match plays as it was played.
public final class ReplayAgent implements Agent {

    private final List<Action> actions;
    private int applied;

    private ReplayAgent(List<Action> actions) {
        this.actions = actions;
    }

    /// An agent for a Seat of `replay`'s Match.
    ///
    /// @throws IllegalArgumentException when the replay ends in a concession, which no agent can play
    public static ReplayAgent of(Replay replay) {
        Objects.requireNonNull(replay, "replay");
        if (replay.conceded().isPresent()) {
            throw new IllegalArgumentException("a conceded Match cannot be played back by its Seats");
        }
        return new ReplayAgent(replay.actions());
    }

    @Override
    public synchronized Action choose(GameState state, List<Action> legalActions) {
        if (applied >= actions.size()) {
            throw new IllegalStateException("the replay has no action " + applied);
        }
        var action = actions.get(applied);
        if (!legalActions.contains(action)) {
            throw new IllegalStateException("the replay's action " + applied + " is not legal here: " + action);
        }
        return action;
    }

    @Override
    public boolean watches() {
        return true;
    }

    @Override
    public synchronized void observed(GameState before, Action action, GameState after) {
        applied++;
    }

    /// The actions applied so far.
    public synchronized int applied() {
        return applied;
    }
}
