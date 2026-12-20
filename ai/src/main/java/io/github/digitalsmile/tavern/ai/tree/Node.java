package io.github.digitalsmile.tavern.ai.tree;

import java.util.HashMap;
import java.util.Map;

/// A node of the search tree: the position after an edge's action, as statistics over every sample
/// that reached it. Values are from the searching player's view, in `0..1`.
final class Node {

    final double prior;
    final Map<ActionKey, Node> children = new HashMap<>();
    int visits;
    int available;
    double total;
    double squares;
    double worst = 1;
    int roundsWon;

    Node(double prior) {
        this.prior = prior;
    }

    /// Mean value for the searching player; `0.5` before any visit.
    double mean() {
        return visits == 0 ? 0.5 : total / visits;
    }

    /// Standard deviation of the values seen.
    double spread() {
        if (visits < 2) {
            return 0;
        }
        double mean = mean();
        return Math.sqrt(Math.max(0, squares / visits - mean * mean));
    }

    /// The share of visits whose line won the round.
    double roundRate() {
        return visits == 0 ? 0 : (double) roundsWon / visits;
    }

    void add(double value, boolean wonRound) {
        visits++;
        total += value;
        squares += value * value;
        worst = Math.min(worst, value);
        roundsWon += wonRound ? 1 : 0;
    }
}
