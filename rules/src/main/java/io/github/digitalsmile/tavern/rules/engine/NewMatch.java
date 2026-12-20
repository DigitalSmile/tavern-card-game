package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.Objects;

/// A freshly started match: the state waiting for the first mulligan action, and the events of
/// the start (coin flip, round start, opening draws).
public record NewMatch(GameState state, List<Event> events) {

    public NewMatch {
        Objects.requireNonNull(state, "state");
        events = List.copyOf(events);
    }
}
