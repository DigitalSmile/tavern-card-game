package io.github.digitalsmile.tavern.app.i18n;

/// The deck builder (ADR 0077): its counts, filters, card description and why a card is refused.
public enum BuilderMsg implements Msg {

    BUILDER_CHOOSE_LEADER,
    BUILDER_LEADER_ABILITY,
    BUILDER_STRATAGEM,
    BUILDER_PROVISIONS,
    BUILDER_UNITS,
    BUILDER_CARDS,
    // A count plate's value under its caption (ADR 0196).
    BUILDER_STAT_VALUE,
    BUILDER_NAME,
    BUILDER_SEARCH,
    BUILDER_PAGE,
    BUILDER_EMPTY,
    BUILDER_DECK_EMPTY,
    BUILDER_SAVE,
    BUILDER_DISCARD,
    BUILDER_HINT,
    BUILDER_ALL,
    BUILDER_UNITS_ONLY,
    BUILDER_SPECIALS_ONLY,
    BUILDER_ARTIFACTS_ONLY,
    BUILDER_BAD_NAME,

    // The filters' captions (ADR 0193).
    BUILDER_FILTER_TYPE,
    BUILDER_FILTER_COLOR,
    BUILDER_FILTER_PROVISIONS,
    BUILDER_FILTER_POWER,

    // The card description (ADR 0192).
    TIP_STATS,
    TIP_UNIT_STATS,

    // Why a card is not added.
    REFUSAL_NOT_COLLECTIBLE,
    REFUSAL_WRONG_SLOT,
    REFUSAL_OTHER_FACTION,
    REFUSAL_NOT_OWNED,
    REFUSAL_NO_COPIES_LEFT,
    REFUSAL_DECK_FULL,
    REFUSAL_NO_PROVISIONS,
    REFUSAL_TOO_MANY_OFF_FACTION
}
