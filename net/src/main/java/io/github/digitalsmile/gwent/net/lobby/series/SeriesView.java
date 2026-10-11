package io.github.digitalsmile.gwent.net.lobby.series;

import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Series over the network as one client sees it (game-flow 7.5, ADR 0200). Entrants are numbered as
/// in the lobby, the first being the Series' entrant A.
///
/// @param format   how it is played
/// @param lineups  both Lineups, shown once every Lineup is in
/// @param banned   the decks banned from each Lineup
/// @param matches  the Matches so far
/// @param step     where it stands
/// @param you      the client's entrant, −1 for a spectator
/// @param chosen   whether each entrant made the Ban or pick the step waits for
/// @param picked   the client's own pick for the next Match, until the Match starts
/// @param timeLeft the time left to ban or pick, when the game has a turn timer
/// @param winner   the entrant who took the Series, once over; empty while on, or for one abandoned
/// @param forfeits the Matches each entrant forfeited
public record SeriesView(SeriesFormat format, List<List<DeckLabel>> lineups, List<List<String>> banned,
                         List<PlayedMatch> matches, SeriesStep step, int you, List<Boolean> chosen,
                         Optional<String> picked, Optional<Duration> timeLeft, Optional<Integer> winner,
                         List<Integer> forfeits) {

    public SeriesView {
        Objects.requireNonNull(format, "format");
        lineups = lineups.stream().<List<DeckLabel>>map(List::copyOf).toList();
        banned = banned.stream().<List<String>>map(List::copyOf).toList();
        matches = List.copyOf(matches);
        Objects.requireNonNull(step, "step");
        chosen = List.copyOf(chosen);
        Objects.requireNonNull(picked, "picked");
        Objects.requireNonNull(timeLeft, "timeLeft");
        Objects.requireNonNull(winner, "winner");
        forfeits = List.copyOf(forfeits);
    }
}
