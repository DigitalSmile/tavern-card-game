package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.roster.rating.Elo;

import java.util.Objects;

/// The Score of one Match against a Remote player (game-flow 4.1, ADR 0200): Score's `T` is replaced by
/// `E = 2 × (1 − p)`, clamped to 0.2–1.8, where `p` is the player's expected win probability from both
/// players' multiplayer ratings, and `D` is 1. Beating someone rated far above pays up to 1.8 times
/// the base; beating someone far below, 0.2 times. `F` is one half when an entrant declined the Stake of a
/// multiplayer `run`'s Series (ADR 0231), else 1.
///
/// @param rating         the player's multiplayer rating
/// @param opponentRating the other player's
/// @param result         how the Match ended (`R`)
/// @param declinedStake  whether an entrant declined the Series' Stake (`F` 0.5)
/// @param margin         the player's point leads summed over the rounds they won, before the cap
public record RemoteScore(int rating, int opponentRating, Result result, boolean declinedStake, int margin) {

    /// `E`'s bounds.
    public static final double MIN_FACTOR = 0.2;
    public static final double MAX_FACTOR = 1.8;

    public RemoteScore {
        Objects.requireNonNull(result, "result");
        if (margin < 0) {
            throw new IllegalArgumentException("a negative margin: " + margin);
        }
    }

    /// A Match played for no Stake, or for one nobody declined.
    public RemoteScore(int rating, int opponentRating, Result result, int margin) {
        this(rating, opponentRating, result, false, margin);
    }

    /// `p`: the player's expected win probability by the Elo rule.
    public double expected() {
        return Elo.expected(rating, opponentRating);
    }

    /// `E`.
    public double factor() {
        return Math.clamp(2 * (1 - expected()), MIN_FACTOR, MAX_FACTOR);
    }

    /// `M`: the margin up to its cap; nothing on a loss.
    public int marginPoints() {
        return result.lost() ? 0 : Math.min(margin, Score.MARGIN_CAP);
    }

    /// The points booked.
    public int points() {
        return (int) Math.round(100 * factor() * result.scoreFactor() * (declinedStake ? 0.5 : 1)) + marginPoints();
    }
}
