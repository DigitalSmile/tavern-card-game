package io.github.digitalsmile.gwent.app.settings;

import io.github.digitalsmile.gwent.app.i18n.Language;

import java.util.Objects;

/// What the player chose in the menu (ADR 0048): kept between runs by a [SettingsStore].
///
/// @param language the HUD's and the cards' language
public record Settings(Language language) {

    /// English.
    public static final Settings DEFAULT = new Settings(Language.ENGLISH);

    public Settings {
        Objects.requireNonNull(language, "language");
    }

    public Settings withLanguage(Language language) {
        return new Settings(language);
    }
}
