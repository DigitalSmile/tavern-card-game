package io.github.digitalsmile.tavern.app.i18n;

/// A Series' page (ADR 0169): its bans, its matches, its outcome and its stake (ADR 0186).
public enum SeriesMsg implements Msg {

    SERIES_TITLE,
    SERIES_FORMAT,
    SERIES_YOURS,
    SERIES_THEIRS,
    SERIES_RETIRED,
    SERIES_BANNED,
    SERIES_BAN,
    SERIES_CHOOSE,
    SERIES_MATCH,
    SERIES_WON,
    SERIES_LOST,
    SERIES_DRAWN,
    SERIES_OVER_WON,
    SERIES_OVER_LOST,
    SERIES_BACK,

    // The stake.
    SERIES_STAKE,
    SERIES_STAKE_CARD,
    SERIES_STAKE_GO,
    SERIES_DECLINE,
    SERIES_STAKES_HELD,
    SERIES_NO_BAND,
    SERIES_DECLINED
}
