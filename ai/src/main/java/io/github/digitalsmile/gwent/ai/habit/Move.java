package io.github.digitalsmile.gwent.ai.habit;

import java.util.Arrays;
import java.util.Locale;

/// The kind of action a [Lean] is about (ADR 0103).
public enum Move {
    /// Playing a hand card that passes the lean's test.
    PLAY,
    /// Using the Order of a board unit that passes the test.
    ORDER,
    /// Using the leader ability.
    LEADER,
    /// Picking an enemy unit that passes the test as a target.
    TARGET_ENEMY,
    /// Picking an own unit that passes the test as a target.
    TARGET_ALLY,
    /// Passing.
    PASS,
    /// Playing a unit by its points per provision: the best of the hand gets the whole weight, the
    /// worst none ("highest points per provision first").
    EFFICIENT;

    /// The word in a deck file: `play`, `target-enemy`.
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Move parse(String word) {
        return Arrays.stream(values()).filter(move -> move.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no move " + word));
    }
}
