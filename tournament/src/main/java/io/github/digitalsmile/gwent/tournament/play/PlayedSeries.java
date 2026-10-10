package io.github.digitalsmile.gwent.tournament.play;

import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.tournament.series.Series;

import java.util.List;
import java.util.Objects;

/// A Series played to its end, with every Match's replay (game-flow 7.3: "Every Match is watchable as a
/// replay").
///
/// @param series  the Series as it ended
/// @param replays each Match's replay, in the order played
public record PlayedSeries(Series series, List<Replay> replays) {

    public PlayedSeries {
        Objects.requireNonNull(series, "series");
        replays = List.copyOf(replays);
        if (!series.over() || replays.size() != series.matches().size()) {
            throw new IllegalArgumentException("a played Series is over and has a replay per Match");
        }
    }
}
