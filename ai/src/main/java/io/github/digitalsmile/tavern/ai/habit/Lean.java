package io.github.digitalsmile.tavern.ai.habit;

import java.util.Objects;
import java.util.Set;

/// One soft preference of a [Habit]: actions of `move` on a card passing `card` gain `weight` in the
/// Habit score, in the listed rounds.
///
/// @param move   the kind of action
/// @param card   the card the action plays, orders or targets; [CardTest#ANY] for a move without one
/// @param rounds the rounds it holds in (1–3); empty for every round
/// @param weight `-1` to `1`; negative leans away ("golds last")
public record Lean(Move move, CardTest card, Set<Integer> rounds, double weight) {

    public Lean {
        Objects.requireNonNull(move, "move");
        Objects.requireNonNull(card, "card");
        rounds = Set.copyOf(rounds);
        if (!(weight >= -1 && weight <= 1)) {
            throw new IllegalArgumentException("a lean's weight must be in [-1, 1]: " + weight);
        }
    }

    /// A lean in every round.
    public Lean(Move move, CardTest card, double weight) {
        this(move, card, Set.of(), weight);
    }

    /// Whether it holds in `round`.
    public boolean holdsIn(int round) {
        return rounds.isEmpty() || rounds.contains(round);
    }
}
