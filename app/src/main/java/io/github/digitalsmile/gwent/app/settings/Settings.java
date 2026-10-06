package io.github.digitalsmile.gwent.app.settings;

import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;

import java.util.Objects;

/// What the player chose in the menu (ADR 0048, ADR 0049): kept between runs by a [SettingsStore].
///
/// @param language the HUD's and the cards' language
/// @param cards    how the cards look
public record Settings(Language language, CardStyle cards) {

    /// English, the cards' artwork.
    public static final Settings DEFAULT = new Settings(Language.ENGLISH, CardStyle.ARTWORK);

    public Settings {
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(cards, "cards");
    }

    public Settings withLanguage(Language language) {
        return new Settings(language, cards);
    }

    public Settings withCards(CardStyle cards) {
        return new Settings(language, cards);
    }
}
