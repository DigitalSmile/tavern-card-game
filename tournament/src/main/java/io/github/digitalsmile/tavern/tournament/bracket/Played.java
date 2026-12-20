package io.github.digitalsmile.tavern.tournament.bracket;

import java.util.Objects;

/// A Fixture with its outcome.
public record Played(Fixture fixture, SeriesOutcome outcome) {

    public Played {
        Objects.requireNonNull(fixture, "fixture");
        Objects.requireNonNull(outcome, "outcome");
    }
}
