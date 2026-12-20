package io.github.digitalsmile.tavern.app.i18n;

import java.util.Locale;

/// The languages the game speaks (plan section 5: English and Russian; ADR 0048): the HUD's texts
/// and the cards' names, abilities and flavour, which come from the dump's string tables.
public enum Language {

    ENGLISH("en", "English"),
    RUSSIAN("ru", "Русский");

    private final String code;
    private final String endonym;

    Language(String code, String endonym) {
        this.code = code;
        this.endonym = endonym;
    }

    /// The dump's locale (`en`, `ru`), also the suffix of the text bundle.
    public String code() {
        return code;
    }

    /// The locale of upper-casing and other text rules.
    public Locale locale() {
        return Locale.forLanguageTag(code);
    }

    /// The language's name in itself: what the menu shows, whatever the current language.
    public String endonym() {
        return endonym;
    }

    /// The language of `code` (`en`, `ru`, any case).
    ///
    /// @throws IllegalArgumentException for a language the game does not speak
    public static Language parse(String code) {
        var wanted = code.strip().toLowerCase(Locale.ROOT);
        for (var language : values()) {
            if (language.code.equals(wanted)) {
                return language;
            }
        }
        throw new IllegalArgumentException("no language " + code + "; the game speaks en and ru");
    }
}
