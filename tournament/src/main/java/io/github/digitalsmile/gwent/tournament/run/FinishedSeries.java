package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.series.Series;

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
