package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.Objects;

/// Outcome of re-running a replay.
///
/// @param finalState  state after the last action
/// @param hash        `finalState.hash()`
/// @param eventCount  events emitted by match start and all actions
public record ReplayResult(GameState finalState, long hash, int eventCount) {

    public ReplayResult {
        Objects.requireNonNull(finalState, "finalState");
    }
}
