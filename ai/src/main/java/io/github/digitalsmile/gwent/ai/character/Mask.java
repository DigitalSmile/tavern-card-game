package io.github.digitalsmile.gwent.ai.character;

import java.util.Arrays;
import java.util.Locale;

/// An evaluation term a Flaw sets to zero (game-flow 2.1: "a Values term set to zero"), as tier 1
/// has them (ADR 0099), or halves (ADR 0116).
public enum Mask {
    /// The score difference on the board.
    TEMPO,
    /// Card advantage: the Character ignores what its plays cost in cards.
    CARDS,
    /// Engine value: the Character never sets up.
    ENGINE,
    /// The row effects' coming damage: wide rows under a hazard look as good as any.
    HAZARD,
    /// Provisions kept for a later round.
    FINISHER,
    /// Half the row effects' coming damage (Vaska: "row hazard halved").
    HAZARD_HALVED;

    /// The word in a Profile: `cards`, `hazard`, `hazard-halved`.
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Mask parse(String word) {
        return Arrays.stream(values()).filter(mask -> mask.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no masked term " + word));
    }
}
