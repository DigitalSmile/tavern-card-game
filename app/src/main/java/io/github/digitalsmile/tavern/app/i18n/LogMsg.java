package io.github.digitalsmile.tavern.app.i18n;

/// The match log's lines, one per event worth noticing from the human's seat, and the verdicts the
/// log, the prompt and the result screen say (ADR 0048).
public enum LogMsg implements Msg {

    LOG_YOU_FIRST,
    LOG_OPPONENT_FIRST,
    LOG_ROUND,
    LOG_YOU_SWAP,
    LOG_YOU_PLAY_ON_ROW,
    LOG_OPPONENT_PLAYS_ON_ROW,
    LOG_YOU_PLAY,
    LOG_OPPONENT_PLAYS,
    LOG_YOU_USE_ORDER,
    LOG_OPPONENT_USES_ORDER,
    LOG_POWER,
    LOG_GAINS,
    LOG_LOSES,
    LOG_DESTROYED,
    LOG_BANISHED,
    LOG_APPEARS_YOURS,
    LOG_APPEARS_THEIRS,
    LOG_SUMMONED_YOURS,
    LOG_SUMMONED_THEIRS,
    LOG_YOU_PASS,
    LOG_OPPONENT_PASSES,
    // A concession (ADR 0095).
    LOG_YOU_CONCEDE,
    LOG_OPPONENT_CONCEDES,
    LOG_ROUND_ENDED,
    LOG_MATCH_ENDED,
    LOG_YOU_SET_FACE_DOWN,
    LOG_OPPONENT_SETS_FACE_DOWN,
    LOG_FLIPPED,
    A_CARD,
    ROW_IN_MELEE,
    ROW_IN_RANGED,

    // Verdicts.
    VERDICT_YOU_WIN_ROUND,
    VERDICT_OPPONENT_WINS_ROUND,
    VERDICT_ROUND_DRAW,
    VERDICT_YOU_WIN_MATCH,
    VERDICT_OPPONENT_WINS_MATCH,
    VERDICT_MATCH_DRAW
}
