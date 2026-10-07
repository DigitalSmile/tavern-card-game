package io.github.digitalsmile.gwent.app.settings;

import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;

import java.util.Objects;

/// What the player chose in the menu (ADR 0048, ADR 0049, ADR 0072): kept between runs by a
/// [SettingsStore].
///
/// @param language the HUD's and the cards' language
/// @param cards    how the cards look
/// @param premium  which premium cards play their video
public record Settings(Language language, CardStyle cards, PremiumPolicy premium) {

    /// English, the cards' artwork, the premium cards in focus playing (ADR 0074).
    public static final Settings DEFAULT = new Settings(Language.ENGLISH, CardStyle.ARTWORK, PremiumPolicy.FOCUSED);

    public Settings {
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(premium, "premium");
    }

    /// The language and card style, the premium cards in focus playing.
    public Settings(Language language, CardStyle cards) {
        this(language, cards, PremiumPolicy.FOCUSED);
    }

    public Settings withLanguage(Language language) {
        return new Settings(language, cards, premium);
    }

    public Settings withCards(CardStyle cards) {
        return new Settings(language, cards, premium);
    }

    public Settings withPremium(PremiumPolicy premium) {
        return new Settings(language, cards, premium);
    }
}
