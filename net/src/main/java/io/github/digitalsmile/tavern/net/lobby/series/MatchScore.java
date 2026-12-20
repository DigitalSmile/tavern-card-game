package io.github.digitalsmile.tavern.net.lobby.series;

import io.github.digitalsmile.tavern.profile.record.Result;

import java.util.Objects;

/// What one Match of a Series earned a person (game-flow 4.1, ADR 0200): its Score against a Remote
/// player and the move of their multiplayer rating. Their game books it into their Record.
///
/// @param match         the Match's number in the Series, from 0
/// @param result        how it ended for them
/// @param points        the Score booked
/// @param factorPercent `E` in hundredths
/// @param ratingBefore  their multiplayer rating before the Match
/// @param ratingAfter   and after it
public record MatchScore(int match, Result result, int points, int factorPercent, int ratingBefore, int ratingAfter) {

    public MatchScore {
        Objects.requireNonNull(result, "result");
    }
}
