package io.github.digitalsmile.tavern.app.card.face;

import java.util.Locale;

/// How the cards look (ADR 0049), chosen in the menu.
public enum CardStyle {

    /// The procedural faces (faction tint, frame, badge), with the card's name on its banner.
    SIMPLE,
    /// The card's art in the card database's frame set, with its name on a ribbon; the factions' backs.
    ARTWORK;

    /// `simple` or `artwork`, any case.
    ///
    /// @throws IllegalArgumentException for another word
    public static CardStyle parse(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "simple" -> SIMPLE;
            case "artwork", "art" -> ARTWORK;
            default -> throw new IllegalArgumentException("no card style " + text + "; simple or artwork");
        };
    }

    /// The word [#parse] reads.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
