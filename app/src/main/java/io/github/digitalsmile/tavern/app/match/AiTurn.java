package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.Objects;
import java.util.function.Supplier;

/// The AI's move being worked out: the session revision it was taken at, and the search, safe to
/// run on any thread since it only sees a copy of the state.
public record AiTurn(long revision, Supplier<Action> search) {

    public AiTurn {
        Objects.requireNonNull(search, "search");
    }
}
