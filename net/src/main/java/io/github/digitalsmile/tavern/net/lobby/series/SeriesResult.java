package io.github.digitalsmile.tavern.net.lobby.series;

import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// How a Series over the network ended (ADR 0200).
///
/// @param winner   the entrant who took it; empty for one abandoned, both having forfeited twice
/// @param matches  every Match, as the Series counts them
/// @param replays  the replay of every Match played, in order
/// @param forfeits the Matches each entrant forfeited
/// @param points   the Score each entrant earned over its Matches (ADR 0202): a person's as booked, a Character's
///                 against the person's rating band
/// @param escrow   what it was played for (ADR 0231): both Stakes held, or none and why
public record SeriesResult(Optional<Side> winner, List<PlayedMatch> matches, List<Replay> replays,
                           Pair<Integer> forfeits, Pair<Integer> points, Escrow escrow) {

    public SeriesResult {
        Objects.requireNonNull(winner, "winner");
        matches = List.copyOf(matches);
        replays = List.copyOf(replays);
        Objects.requireNonNull(forfeits, "forfeits");
        Objects.requireNonNull(points, "points");
        Objects.requireNonNull(escrow, "escrow");
    }

    /// The Matches `side` won.
    public int wins(Side side) {
        return (int) matches.stream().filter(match -> match.winner().equals(Optional.of(side))).count();
    }
}
