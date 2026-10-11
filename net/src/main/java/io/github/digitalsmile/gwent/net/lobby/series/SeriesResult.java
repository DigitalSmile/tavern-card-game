package io.github.digitalsmile.gwent.net.lobby.series;

import io.github.digitalsmile.gwent.rules.replay.Replay;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// How a Series over the network ended (ADR 0200).
///
/// @param winner   the entrant who took it, 0 or 1; empty for one abandoned, both having forfeited twice
/// @param matches  every Match, as the Series counts them
/// @param replays  the replay of every Match played, in order
/// @param forfeits the Matches each entrant forfeited
/// @param points   the Score each entrant earned over its Matches (ADR 0202): a person's as booked, a Character's
///                 against the person's rating band
public record SeriesResult(Optional<Integer> winner, List<PlayedMatch> matches, List<Replay> replays,
                           List<Integer> forfeits, List<Integer> points) {

    public SeriesResult {
        Objects.requireNonNull(winner, "winner");
        matches = List.copyOf(matches);
        replays = List.copyOf(replays);
        forfeits = List.copyOf(forfeits);
        points = List.copyOf(points);
    }

    /// The Matches entrant `side` (0 or 1) won.
    public int wins(int side) {
        return (int) matches.stream().filter(match -> match.winner().equals(Optional.of(side))).count();
    }
}
