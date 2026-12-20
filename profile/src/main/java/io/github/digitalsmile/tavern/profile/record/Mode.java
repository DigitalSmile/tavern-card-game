package io.github.digitalsmile.tavern.profile.record;

import java.util.Arrays;
import java.util.Locale;

/// Where a game's decks come from and what a Match rewards (game-flow section 3).
public enum Mode {
    /// Predefined decks, Score only.
    CLASSIC,
    /// The deck builder, cross-faction, Stakes.
    MODERN;

    /// `classic`, `modern`.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Mode parse(String word) {
        return Arrays.stream(values()).filter(mode -> mode.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Mode " + word));
    }
}
