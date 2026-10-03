package io.github.digitalsmile.gwent.ai.agent;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;

/// A player controller: picks one of the legal actions of the active player. Agents use the
/// same action API as human input (plan section 4.1) and must not mutate `state`.
@FunctionalInterface
public interface Agent {

    /// Chooses one element of `legalActions` (never empty) for `state.activePlayer()`.
    Action choose(GameState state, List<Action> legalActions);
}
