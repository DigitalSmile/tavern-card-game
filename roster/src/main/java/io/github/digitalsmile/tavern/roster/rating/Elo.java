package io.github.digitalsmile.tavern.roster.rating;

/// The Elo rule (game-flow 2.5 and 4.1): a rating difference of 400 points stands for ten times the odds
/// of winning. The player's Rating, the Remote Score, and the calibration's measures of Budgets, decks
/// and cards all go by it.
public final class Elo {

    private Elo() {
    }

    /// The expected score of a player rated `rating` against one rated `opponent`, `0..1`:
    /// `1 / (1 + 10^((opponent − rating) / 400))`.
    public static double expected(double rating, double opponent) {
        return 1 / (1 + Math.pow(10, (opponent - rating) / 400.0));
    }

    /// The rating difference whose expected score is `score` (strictly between 0 and 1):
    /// `400 log10(score / (1 − score))`, the inverse of [#expected].
    public static double difference(double score) {
        return 400 * Math.log10(score / (1 - score));
    }

    /// The score of `points` in `games` with a win and a loss added, so it lies strictly between 0 and 1:
    /// `(points + 1) / (games + 2)`.
    public static double smoothed(double points, int games) {
        return (points + 1) / (games + 2);
    }

    /// The rating difference of `points` in `games`, a win and a loss added so it stays finite: the
    /// [#difference] of the [#smoothed] score.
    public static double ofPoints(double points, int games) {
        return difference(smoothed(points, games));
    }
}
