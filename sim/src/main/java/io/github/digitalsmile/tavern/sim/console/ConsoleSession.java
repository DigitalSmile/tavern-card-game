package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.state.Outcome;

import java.util.Objects;
import java.util.Optional;

/// What a console match produced.
///
/// @param result     match outcome, empty if the human quit or the input ended
/// @param replay     replay of every applied action
/// @param finalHash  state hash when the session ended
public record ConsoleSession(Optional<Outcome> result, Replay replay, long finalHash) {

    public ConsoleSession {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(replay, "replay");
    }
}
