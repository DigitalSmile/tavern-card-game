package io.github.digitalsmile.tavern.net.lobby.series;

import io.github.digitalsmile.tavern.net.lobby.run.StakeView;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Series over the network as one of its entrants sees it (game-flow 7.5, ADR 0200). Entrants are its
/// sides; a [Pair] holds A's, then B's.
///
/// @param format   how it is played
/// @param lineups  both Lineups, shown once every Lineup is in
/// @param banned   the decks banned from each Lineup
/// @param matches  the Matches so far
/// @param step     where it stands
/// @param you      the client's side
/// @param chosen   whether each entrant made the Ban or pick the step waits for
/// @param picked   the client's own pick for the next Match, until the Match starts
/// @param timeLeft the time left to ban or pick, when the game has a turn timer
/// @param winner   the entrant who took the Series, once over; empty while on, or for one abandoned
/// @param forfeits the Matches each entrant forfeited
/// @param stakes   in a `run` with Stakes, what the Series is played for (ADR 0231)
public record SeriesView(SeriesFormat format, Pair<List<DeckLabel>> lineups, Pair<List<String>> banned,
                         List<PlayedMatch> matches, SeriesStep step, Side you, Pair<Boolean> chosen,
                         Optional<String> picked, Optional<Duration> timeLeft, Optional<Side> winner,
                         Pair<Integer> forfeits, Optional<StakeView> stakes) {

    public SeriesView {
        Objects.requireNonNull(format, "format");
        lineups = new Pair<>(List.copyOf(lineups.a()), List.copyOf(lineups.b()));
        banned = new Pair<>(List.copyOf(banned.a()), List.copyOf(banned.b()));
        matches = List.copyOf(matches);
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(you, "you");
        Objects.requireNonNull(chosen, "chosen");
        Objects.requireNonNull(picked, "picked");
        Objects.requireNonNull(timeLeft, "timeLeft");
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(forfeits, "forfeits");
        Objects.requireNonNull(stakes, "stakes");
    }
}
