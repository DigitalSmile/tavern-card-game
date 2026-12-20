package io.github.digitalsmile.tavern.app.i18n;

/// The match screen's texts: the HUD's buttons and prompt, the choice panel, why a click did nothing,
/// the board's banners and plaques, the result screen, the card picker, the graveyard browser, the
/// history strip and the inspect view.
public enum MatchMsg implements Msg {

    // The HUD's buttons and prompt.
    ROUND,
    COMMAND_DONE,
    COMMAND_PASS,
    COMMAND_END_TURN,
    COMMAND_LEADER,
    LEADER_ABILITY,
    PROMPT_MATCH_OVER,
    PROMPT_WATCHING,
    PROMPT_OPPONENT_MULLIGAN,
    PROMPT_OPPONENT_THINKING,
    PROMPT_MULLIGAN,
    PROMPT_PLAY_SPECIAL,
    PROMPT_PLAY_UNIT,
    PROMPT_ORDERS_OR_END,
    PROMPT_YOUR_TURN,

    // The choice panel.
    QUESTION_FROM,
    QUESTION,
    CHOOSE_TARGETS,
    CHOOSE_TARGET,
    CHOOSE_ROW,
    CHOOSE_CARD,
    CHOOSE_YES_NO,
    OPTION_SKIP,
    OPTION_YES,
    OPTION_NO,
    // The coin as the turn button (ADR 0125): its caption's second line.
    COIN_HOLD_TO_PASS,
    WHERE_YOURS,
    WHERE_ENEMY,

    // Why a click did nothing.
    WAIT_FOR_OPPONENT,
    NOT_ALLOWED,
    NOT_YOUR_MOVE,
    PICK_A_CARD_TO_SWAP,
    CHOOSE_MARKED,
    CARD_HAS_NOTHING_TO_DO,
    PICK_UP_FIRST,
    CANNOT_PLAY_NOW,
    DROP_ON_A_ROW,
    NOT_THAT_ROW,

    // The board's banners and plaques.
    BANNER_YOU_FIRST,
    BANNER_OPPONENT_FIRST,
    BANNER_YOUR_TURN,
    BANNER_OPPONENT_TURN,
    BANNER_ROUND_WON,
    BANNER_ROUND_LOST,
    BANNER_ROUND_DRAWN,
    BANNER_ROUND_SCORE,
    PASSED,

    // The result screen, and a random game's or a Tournament match's lines on it.
    VICTORY,
    DEFEAT,
    DRAW,
    RESULT_ROUND,
    RESULT_ROUNDS_WON,
    NEW_MATCH,
    RESULT_PLAY_AGAIN,
    RESULT_ROUND_NAME,
    RESULT_CONTINUE,
    RESULT_SCORE,
    RESULT_RATING,
    RESULT_RATING_MODERN,
    RESULT_NOT_KEPT,

    // The card picker (ADR 0057).
    PICK_MULLIGAN,
    PICK_MULLIGAN_PROMPT,
    PICK_CHOICE_PROMPT,
    PICK_CHOICE_PROMPT_MANY,
    PICK_HIDE,
    PICK_SHOW,

    // The graveyard browser and the history strip (ADR 0058).
    BROWSE_YOUR_GRAVEYARD,
    BROWSE_ENEMY_GRAVEYARD,
    BROWSE_EMPTY,
    FILTER_ALL,
    FILTER_UNITS,
    FILTER_SPECIALS,
    FILTER_ARTIFACTS,
    HISTORY,

    // The inspect view.
    INSPECT_KEYWORDS,
    INSPECT_EFFECTS,
    INSPECT_NO_EFFECTS,
    EFFECT_BOOSTED,
    EFFECT_DAMAGED,
    EFFECT_TURNS,
    EFFECT_COUNTER,
    EFFECT_ARMOR,
    EFFECT_CHARGES,
    EFFECT_COOLDOWN
}
