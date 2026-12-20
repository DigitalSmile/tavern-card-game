package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.series.Series;

import java.util.Objects;

/// The player's Series that ended last, for its page to show how it ended (ADR 0169).
///
/// @param fixture the Series' place in the Cup
/// @param series  the Series as it ended
public record FinishedSeries(Fixture fixture, Series series) {

    public FinishedSeries {
        Objects.requireNonNull(fixture, "fixture");
        Objects.requireNonNull(series, "series");
    }
}
