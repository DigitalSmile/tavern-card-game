package io.github.digitalsmile.tavern.app.i18n;

/// The deck library (ADR 0190), a new deck, and a deck's validation line (ADR 0076).
public enum DecksMsg implements Msg {

    DECKS_TITLE,
    DECKS_NEW,
    DECKS_COUNTS,
    DECKS_DELETE,
    DECKS_BACK,
    DECK_NEW_NAME,
    NEW_DECK_FACTION,
    DECK_LEGAL,
    DECK_DROPPED,
    DECK_GONE,

    // A deck's validation line.
    VIOLATION_WRONG_SLOT,
    VIOLATION_NEUTRAL_LEADER,
    VIOLATION_FOREIGN,
    VIOLATION_OFF_FACTION,
    VIOLATION_TOO_FEW_CARDS,
    VIOLATION_TOO_FEW_UNITS,
    VIOLATION_PROVISIONS,
    VIOLATION_COPIES,
    VIOLATION_NOT_IMPLEMENTED
}
