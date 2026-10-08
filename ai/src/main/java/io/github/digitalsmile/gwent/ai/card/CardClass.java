package io.github.digitalsmile.gwent.ai.card;

import java.util.Arrays;
import java.util.Locale;

/// What a card does, as far as the Characters' rules and Values care (ADR 0105): `answers` keeps
/// removal, Signature rules answer engines, boost a Grace unit, protect a damaged ally, draw first.
public enum CardClass {
    /// Damages, destroys, locks, poisons, banishes, seizes or resets an enemy unit.
    REMOVAL,
    /// A unit that keeps making points: an Order, a turn end, a "whenever".
    ENGINE,
    /// Boosts another unit.
    BOOST,
    /// Shields, heals or gives Vitality.
    PROTECT,
    /// Draws, tutors or fixes the hand.
    DRAW;

    /// The word in a file: `removal`.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static CardClass parse(String word) {
        return Arrays.stream(values()).filter(value -> value.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no card class " + word));
    }
}
