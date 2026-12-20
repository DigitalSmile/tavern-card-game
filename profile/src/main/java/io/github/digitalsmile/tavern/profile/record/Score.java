package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;

import java.util.Objects;

/// The Score of one Match (game-flow 4.1): `round(100 × T × R × D × F) + M`.
///
/// @param opponent      the opponent Character's Tier (`T`)
/// @param result        how the Match ended (`R`)
/// @param difficulty    the difficulty it was played at (`D`)
/// @param declinedStake whether an entrant declined the Stake of a Modern Run's Series (`F` 0.5)
/// @param margin        the player's point leads summed over the rounds they won, before the cap
public record Score(StrengthTier opponent, Result result, Difficulty difficulty, boolean declinedStake, int margin) {

    /// The most `M` adds.
    public static final int MARGIN_CAP = 50;

    public Score {
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(difficulty, "difficulty");
        if (margin < 0) {
            throw new IllegalArgumentException("a negative margin: " + margin);
        }
    }

    /// `M`: the margin up to its cap; nothing on a loss.
    public int marginPoints() {
        return result.lost() ? 0 : Math.min(margin, MARGIN_CAP);
    }

    /// The points booked.
    public int points() {
        double factor = opponent.scoreFactor() * result.scoreFactor() * difficulty.scoreFactor()
                * (declinedStake ? 0.5 : 1);
        return (int) Math.round(100 * factor) + marginPoints();
    }
}
