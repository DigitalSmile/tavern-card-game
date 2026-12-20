package io.github.digitalsmile.tavern.ai.agent;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.function.BooleanSupplier;

/// A player controller: picks one of the legal actions of the active player. Agents use the
/// same action API as human input (plan section 4.1) and must not mutate `state`.
@FunctionalInterface
public interface Agent {

    /// Chooses one element of `legalActions` (never empty) for `state.activePlayer()`.
    Action choose(GameState state, List<Action> legalActions);

    /// Whether it follows the match through [#observed] (ADR 0106); the host copies its state before
    /// each action only for an agent that does.
    default boolean watches() {
        return false;
    }

    /// Hears an action applied to the match: `before` the state it was applied to, `after` the result.
    /// Neither may be changed, and like [#choose] the agent reads only what its player may know.
    default void observed(GameState before, Action action, GameState after) {
    }

    /// Thinks ahead as player `me` about `state`, where someone else is to act, until `stop` says so
    /// (or it has thought enough). `state` is the agent's to keep; it may run on another thread, and a
    /// thinking agent makes [#observed] and [#choose] wait until it stops.
    default void ponder(GameState state, int me, BooleanSupplier stop) {
    }
}
