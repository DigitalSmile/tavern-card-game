package io.github.digitalsmile.tavern.app.i18n;

/// The main menu and the profile (ADR 0076), New game and Load (ADR 0096).
public enum HomeMsg implements Msg {

    HOME_TITLE,
    LOADING,
    HOME_NEW_GAME,
    HOME_LOAD,
    HOME_DECKS,
    HOME_FREE_PLAY,
    PROFILE_UNREADABLE,
    PROFILE_NEW,
    PROFILE_SET_ASIDE,
    PROFILE_NOT_SAVED,

    // New game.
    NEW_GAME_LOCKED,
    NEW_GAME_RANDOM,
    NEW_GAME_RANDOM_TEXT,
    NEW_GAME_TOURNAMENT,
    NEW_GAME_TOURNAMENT_TEXT,
    NEW_GAME_MULTIPLAYER,
    NEW_GAME_MULTIPLAYER_TEXT,
    NEW_GAME_FREE_PLAY_TEXT,

    // Load: the saves and the records.
    LOAD_SAVES,
    LOAD_NO_SAVES,
    LOAD_SAVE,
    LOAD_SAVE_MODERN,
    LOAD_RESUME,
    LOAD_DELETE,
    LOAD_SAVE_BROKEN,
    LOAD_RUN,
    LOAD_RUN_BETWEEN,
    LOAD_RUN_MODERN,
    LOAD_RUN_BETWEEN_MODERN,
    LOAD_RECORDS,
    LOAD_NO_RECORDS
}
