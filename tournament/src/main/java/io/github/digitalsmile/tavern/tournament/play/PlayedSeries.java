package io.github.digitalsmile.tavern.tournament.play;

import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.series.Series;
import io.github.digitalsmile.tavern.tournament.series.Side;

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

    /// The entrant in the first Seat of Match `index` (from 0): A first, then the Seats change every Match.
    public static Side firstSeat(int index) {
        return index % 2 == 0 ? Side.A : Side.B;
    }

    /// The engine's player number of `side` in Match `index`.
    public static int player(Side side, int index) {
        return side == firstSeat(index) ? 0 : 1;
    }
}
