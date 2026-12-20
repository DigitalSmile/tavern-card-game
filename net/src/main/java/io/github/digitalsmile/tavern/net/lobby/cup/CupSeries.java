package io.github.digitalsmile.tavern.net.lobby.cup;

import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;

import java.util.Objects;
import java.util.Optional;

/// One Series of a multiplayer Cup as everyone sees it (ADR 0202). The entrants are indices of
/// [CupView#entrants].
///
/// @param round   the round, from 0
/// @param slot    its place in the round
/// @param a       the entrant seeded higher, the Series' side A
/// @param b       the other; −1 for the bye
/// @param status  where it stands
/// @param outcome how it ended, once played or a bye: who took it, the Matches each side won and the Score each
///                earned; a bye goes to `a` with nothing played
public record CupSeries(int round, int slot, int a, int b, CupSeriesStatus status, Optional<SeriesOutcome> outcome) {

    public CupSeries {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(outcome, "outcome");
    }
}
