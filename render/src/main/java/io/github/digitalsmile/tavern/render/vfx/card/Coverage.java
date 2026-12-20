package io.github.digitalsmile.tavern.render.vfx.card;

import java.util.Locale;

/// How far a card's moment is settled (ADR 0070; design system 6.5, "Coverage").
public enum Coverage {
    /// It has an effect of its own: the class effect, changed.
    OWN,
    /// The class effect is the right answer (plain units, most bronzes).
    CLASS,
    /// Not settled yet: the class effect plays meanwhile.
    TODO;

    /// `own`, `class`, `todo`: the word in an entry's file.
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// The coverage of word `text`.
    ///
    /// @throws IllegalArgumentException for another word
    public static Coverage parse(String text) {
        for (var coverage : values()) {
            if (coverage.key().equals(text)) {
                return coverage;
            }
        }
        throw new IllegalArgumentException("no coverage '" + text + "'; own, class or todo");
    }
}
