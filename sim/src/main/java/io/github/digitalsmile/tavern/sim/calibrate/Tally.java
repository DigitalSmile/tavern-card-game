package io.github.digitalsmile.tavern.sim.calibrate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

/// What a round-robin's matches gave (ADR 0107): each pair's games and points (a win 1, a draw ½), and
/// for each entrant's deck how its cards did when they were played.
///
/// @param names    the entrants, in order
/// @param games    games between entrants `i` and `j`
/// @param points   points `i` took off `j`
/// @param cards    per entrant, per card id of its deck: `{matches it was played in, points in them × 2}`
/// @param failures matches that broke (an exception, or no result)
public record Tally(List<String> names, int[][] games, double[][] points, List<Map<Integer, int[]>> cards,
                    int failures) {

    /// An empty tally of `names`.
    static Tally empty(List<String> names) {
        int n = names.size();
        var cards = new ArrayList<Map<Integer, int[]>>();
        for (int i = 0; i < n; i++) {
            cards.add(new HashMap<>());
        }
        return new Tally(List.copyOf(names), new int[n][n], new double[n][n], cards, 0);
    }

    /// This tally with the games of every pair `keep` holds taken from `other` (same entrants).
    public Tally merge(Tally other, BiPredicate<Integer, Integer> keep) {
        int n = names.size();
        var merged = empty(names);
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                var source = keep.test(Math.min(i, j), Math.max(i, j)) ? other : this;
                merged.games[i][j] = source.games[i][j];
                merged.points[i][j] = source.points[i][j];
            }
        }
        for (int i = 0; i < n; i++) {
            var cards = merged.cards.get(i);
            cards.putAll(this.cards.get(i));
        }
        return new Tally(names, merged.games, merged.points, merged.cards, failures + other.failures);
    }

    /// The matches entrant `i` played.
    public int games(int i) {
        int total = 0;
        for (int count : games[i]) {
            total += count;
        }
        return total;
    }

    /// The points entrant `i` took.
    public double points(int i) {
        double total = 0;
        for (double value : points[i]) {
            total += value;
        }
        return total;
    }
}
