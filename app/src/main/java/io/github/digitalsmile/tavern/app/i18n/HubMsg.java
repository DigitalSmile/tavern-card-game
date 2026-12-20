package io.github.digitalsmile.tavern.app.i18n;

/// A Run's pages between its matches (ADR 0169): the Run hub, watching another Series and a Cup's
/// result.
public enum HubMsg implements Msg {

    HUB_TITLE,
    HUB_SCORE,
    HUB_ROUND,
    HUB_FIXTURE,
    HUB_FIXTURE_PLAYED,
    HUB_TABLE_ROW,
    HUB_NEXT,
    HUB_PLAY,
    HUB_DOSSIER_NONE,
    HUB_DOSSIER,
    HUB_LAST_DECK,
    HUB_LAST_OWN,
    HUB_RECORDS,
    HUB_RECORD,
    HUB_WATCH,
    HUB_WATCH_LINE,
    HUB_WAITING,
    HUB_BUILDING,
    HUB_OUT,
    HUB_RESULT,
    HUB_SAVE_EXIT,
    // A Modern Run's collection and deck (ADR 0184), the Pot (ADR 0186).
    HUB_COLLECTION,
    HUB_DECK,
    HUB_DECK_FLAGGED,
    HUB_EDIT_DECK,
    HUB_POT,
    HUB_POT_NONE,

    // Watching another Series.
    WATCH_TITLE,
    WATCH_RESULT,
    WATCH_MATCH,
    WATCH_WON_BY,
    WATCH_DRAWN,
    WATCH_PLAY,
    WATCH_BACK,

    // A Cup's result, and the Run's end.
    CUP_RESULT_TITLE,
    CUP_STANDING,
    CUP_PLACING_WINNER,
    CUP_PLACING_FINALIST,
    CUP_PLACING_SEMIFINALIST,
    CUP_PLACING_NONE,
    CUP_BONUS,
    CUP_RESULT_ALLOWANCE,
    CUP_POT_TAKES,
    CUP_POT_YOURS,
    CUP_NEXT,
    CUP_END,
    RUN_ENDED
}
