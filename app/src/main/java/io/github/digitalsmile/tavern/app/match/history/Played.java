package io.github.digitalsmile.tavern.app.match.history;

import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;

import java.util.Objects;

/// One card played (ADR 0058): which instance, as which card, by which rules side, and the numbers
/// printed on it.
public record Played(int instance, int cardId, int side, CardDetails.Stats printed) {

    public Played {
        Objects.requireNonNull(printed, "printed");
    }
}
