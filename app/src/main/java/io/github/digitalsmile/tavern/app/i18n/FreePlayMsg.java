package io.github.digitalsmile.tavern.app.i18n;

/// Free play (ADR 0078), and the two sides before a game (ADR 0137).
public enum FreePlayMsg implements Msg {

    FREE_TITLE,
    FREE_PROMPT,
    FREE_YOURS,
    FREE_OPPONENT,
    FREE_AI,
    FREE_AI_RANDOM,
    FREE_AI_LOOKAHEAD,
    FREE_AI_SEARCH,
    // The AI's bar's short words; the chosen one is said in full under it (ADR 0189).
    FREE_AI_RANDOM_SHORT,
    FREE_AI_LOOKAHEAD_SHORT,
    FREE_AI_SEARCH_SHORT,
    FREE_CHARACTER_NOTE,
    FREE_SEED,
    FREE_SEED_HINT,
    FREE_DECKS,
    FREE_NO_DECKS,
    FREE_NEW_DECK,
    FREE_DECK_BUILDER,
    FREE_PLAY,
    FREE_FROM_FREE_PLAY,
    FREE_FROM_COLLECTION,

    // The two sides.
    SIDE_YOU,
    SIDE_OPPONENT,
    SIDE_VERSUS
}
