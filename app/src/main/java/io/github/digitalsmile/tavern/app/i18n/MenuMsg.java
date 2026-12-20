package io.github.digitalsmile.tavern.app.i18n;

/// The match's menu (ADR 0095) and the card settings it shares with the Settings page.
public enum MenuMsg implements Msg {

    MENU,
    MENU_TITLE,
    MENU_LANGUAGE,
    MENU_CARDS,
    STYLE_SIMPLE,
    STYLE_ARTWORK,
    ARTWORK_MISSING,
    // The premium cards' policy (ADR 0072).
    MENU_PREMIUM,
    PREMIUM_OFF,
    PREMIUM_FOCUSED,
    PREMIUM_ALL,
    PREMIUM_MISSING,
    // Back to the main menu (ADR 0076).
    MENU_LEAVE,
    // Quitting the game (ADR 0082).
    MENU_EXIT,
    MENU_SAVE_EXIT,
    MENU_SETTINGS,
    MENU_RESUME,
    MENU_AUTOPLAY,
    MENU_CONCEDE,
    CONCEDE_QUESTION,
    CONCEDE_CANCEL
}
