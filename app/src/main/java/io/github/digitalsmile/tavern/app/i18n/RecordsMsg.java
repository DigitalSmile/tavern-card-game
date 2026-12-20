package io.github.digitalsmile.tavern.app.i18n;

/// The records page: the scores, the Dossiers and what a Character remembers (ADR 0100), the finished
/// Runs.
public enum RecordsMsg implements Msg {

    RECORDS_CLASSIC,
    RECORDS_FACTION,
    RECORDS_MODERN,
    RECORDS_DOSSIERS,
    RECORDS_DOSSIER,
    RECORDS_NO_DOSSIERS,
    RECORDS_FORGET,
    RECORDS_RUNS,
    RECORDS_NO_RUNS,
    RECORDS_RUN,
    RECORDS_RUN_CUP,

    // What a Dossier key records.
    MEMORY_DECKLIST,
    MEMORY_PASS_POINT,
    MEMORY_BLEED_RATE,
    MEMORY_MAX_BURST,
    MEMORY_ROW_PREFERENCE,
    MEMORY_ENGINE_LIST,
    MEMORY_ANSWER_KEPT,
    MEMORY_MULLIGAN_PATTERN,
    MEMORY_TRAP_TRIGGERS
}
