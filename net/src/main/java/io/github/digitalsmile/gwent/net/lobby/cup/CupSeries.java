package io.github.digitalsmile.gwent.net.lobby.cup;

import java.util.Objects;
import java.util.Optional;

/// One Series of a multiplayer Cup as everyone sees it (ADR 0202). The entrants are indices of
/// [CupView#entrants].
///
/// @param round   the round, from 0
/// @param slot    its place in the round
/// @param a       the entrant seeded higher
/// @param b       the other; −1 for the bye
/// @param status  where it stands
/// @param winner  0 for `a`, 1 for `b`, once played
/// @param winsA   the Matches `a` won
/// @param winsB   the Matches `b` won
/// @param pointsA the Score `a` earned
/// @param pointsB the Score `b` earned
public record CupSeries(int round, int slot, int a, int b, CupSeriesStatus status, Optional<Integer> winner, int winsA,
                        int winsB, int pointsA, int pointsB) {

    public CupSeries {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(winner, "winner");
    }
}
