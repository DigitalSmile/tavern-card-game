package io.github.digitalsmile.tavern.host.match;

import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.Objects;
import java.util.function.Supplier;

/// A Character's decision to work out, anywhere: the search over a copy of the host's state taken
/// after the View `sequence` (ADR 0094). The answer goes back to [MatchHost#decide]; once another
/// step was applied it is stale and dropped.
///
/// @param search runs the Character's agent; may run on another thread
public record Deliberation(Seat seat, int sequence, Supplier<Action> search) {

    public Deliberation {
        Objects.requireNonNull(seat, "seat");
        Objects.requireNonNull(search, "search");
    }
}
