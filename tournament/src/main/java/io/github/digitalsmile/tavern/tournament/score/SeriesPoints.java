package io.github.digitalsmile.tavern.tournament.score;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.play.PlayedSeries;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.Objects;

/// A played Series as a Bracket counts it (ADR 0167): who took it, the Matches each won, and each entrant's
/// Score over its Matches ([MatchScoring], `T` the other entrant's Tier). The league's table orders by it after
/// Series and Matches.
///
/// @param reader reads a Match from one side of its replay
public record SeriesPoints(MatchReader reader) {

    public SeriesPoints {
        Objects.requireNonNull(reader, "reader");
    }

    /// The outcome of `played` between an entrant of Tier `tierA` (A) and one of `tierB` (B). The player's
    /// Tier is their rating band.
    public SeriesOutcome outcome(PlayedSeries played, StrengthTier tierA, StrengthTier tierB) {
        var series = played.series();
        int[] points = new int[2];
        for (int index = 0; index < played.replays().size(); index++) {
            for (var side : Side.values()) {
                var read = reader.read(played.replays().get(index), PlayedSeries.player(side, index));
                points[side.ordinal()] += MatchScoring.points(read, side == Side.A ? tierB : tierA);
            }
        }
        return new SeriesOutcome(series.winner().orElseThrow(), series.wins(Side.A), series.wins(Side.B), points[0],
                points[1]);
    }
}
