package io.github.digitalsmile.tavern.profile.record;

/// One ladder of the Record (game-flow 4.1): the Score booked on it and the Matches behind it.
///
/// @param score   the Score booked
/// @param matches the Matches booked
/// @param wins    how many of them were won
public record Standing(long score, int matches, int wins) {

    /// Nothing booked yet.
    public static final Standing EMPTY = new Standing(0, 0, 0);

    public Standing {
        if (score < 0 || matches < 0 || wins < 0 || wins > matches) {
            throw new IllegalArgumentException("not a standing: " + score + ", " + matches + ", " + wins);
        }
    }

    /// This standing with `points` booked that no Match earned: a Cup bonus (ADR 0168).
    public Standing plusBonus(int points) {
        return new Standing(score + points, matches, wins);
    }

    /// This standing with a Match of `points` booked.
    public Standing plus(int points, boolean won) {
        return new Standing(score + points, matches + 1, wins + (won ? 1 : 0));
    }
}
