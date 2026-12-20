package io.github.digitalsmile.tavern.app.match.browse;

import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Msg;
import io.github.digitalsmile.tavern.rules.card.CardType;

/// Which cards of a pile the browser shows (ADR 0058; design system 9.2, "Filter by type").
public enum CardFilter {
    ALL(MatchMsg.FILTER_ALL),
    UNITS(MatchMsg.FILTER_UNITS),
    SPECIALS(MatchMsg.FILTER_SPECIALS),
    ARTIFACTS(MatchMsg.FILTER_ARTIFACTS);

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
