package io.github.digitalsmile.gwent.tournament.score;

import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.record.Result;
import io.github.digitalsmile.gwent.profile.record.Score;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.dossier.MatchReader;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.util.Objects;

/// A played Series as a Bracket counts it (ADR 0167): who took it, the Matches each won, and each entrant's
/// Score over its Matches by game-flow 4.1 at Normal difficulty with no Stake: `T` the other entrant's
/// Tier, `R` the Match's result, `M` its margin. The league's table orders by it after Series and Matches.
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
                var opponent = side == Side.A ? tierB : tierA;
                points[side.ordinal()] += new Score(opponent, Result.of(read), Difficulty.NORMAL, false, read.margin())
                        .points();
            }
        }
        return new SeriesOutcome(series.winner().orElseThrow(), series.wins(Side.A), series.wins(Side.B), points[0],
                points[1]);
    }
}
