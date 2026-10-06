package io.github.digitalsmile.gwent.app.match.browse;

import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.rules.card.CardType;

/// Which cards of a pile the browser shows (ADR 0058; design system 9.2, "Filter by type").
public enum CardFilter {
    ALL(Msg.FILTER_ALL),
    UNITS(Msg.FILTER_UNITS),
    SPECIALS(Msg.FILTER_SPECIALS),
    ARTIFACTS(Msg.FILTER_ARTIFACTS);

    private final Msg label;

    CardFilter(Msg label) {
        this.label = label;
    }

    /// The button's text, with the count as its argument: `Units (5)`.
    public Msg label() {
        return label;
    }

    /// Whether a card of `type` passes.
    public boolean accepts(CardType type) {
        return switch (this) {
            case ALL -> true;
            case UNITS -> type == CardType.UNIT;
            case SPECIALS -> type == CardType.SPECIAL || type == CardType.STRATAGEM;
            case ARTIFACTS -> type == CardType.ARTIFACT;
        };
    }
}
