package io.github.digitalsmile.tavern.app.settings;

import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.render.quality.Tier;

import java.util.Objects;

/// What the player chose in the menus (ADR 0048, ADR 0049, ADR 0072, ADR 0097): kept between runs in
/// the Record by a [SettingsStore] (ADR 0100).
///
/// @param language the HUD's and the cards' language (Gameplay)
/// @param cards    how the cards look (Video)
/// @param premium  which premium cards play their video (Video)
/// @param speed    how fast a match's clips play (Gameplay)
/// @param display  fullscreen or a window (Video)
/// @param quality  the board's render tier (Video, "board and card detail")
/// @param audio      the volumes, kept for when there is sound (Audio)
/// @param difficulty how hard the Characters think, and Score's `D` (Gameplay, ADR 0106)
public record Settings(Language language, CardStyle cards, PremiumPolicy premium, AnimationSpeed speed,
                       DisplayMode display, Tier quality, AudioLevels audio, Difficulty difficulty) {

    /// English, the cards' artwork, the premium cards in focus playing (ADR 0074), clips as designed,
    /// fullscreen, Medium, the default volumes, Normal.
    public static final Settings DEFAULT = new Settings(Language.ENGLISH, CardStyle.ARTWORK, PremiumPolicy.FOCUSED,
            AnimationSpeed.NORMAL, DisplayMode.FULLSCREEN, Tier.MEDIUM, AudioLevels.DEFAULT, Difficulty.NORMAL);

    public Settings {
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(premium, "premium");
        Objects.requireNonNull(speed, "speed");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(quality, "quality");
        Objects.requireNonNull(audio, "audio");
        Objects.requireNonNull(difficulty, "difficulty");
    }

    /// The settings without a difficulty, at Normal.
    public Settings(Language language, CardStyle cards, PremiumPolicy premium, AnimationSpeed speed,
                    DisplayMode display, Tier quality, AudioLevels audio) {
        this(language, cards, premium, speed, display, quality, audio, Difficulty.NORMAL);
    }

    /// The language and card style, everything else as by default.
    public Settings(Language language, CardStyle cards) {
        this(language, cards, DEFAULT.premium, DEFAULT.speed, DEFAULT.display, DEFAULT.quality, DEFAULT.audio,
                DEFAULT.difficulty);
    }

    public Settings withLanguage(Language language) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }

    public Settings withCards(CardStyle cards) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }

    public Settings withPremium(PremiumPolicy premium) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }

    public Settings withSpeed(AnimationSpeed speed) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }

    public Settings withDisplay(DisplayMode display) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }

    public Settings withQuality(Tier quality) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }

    public Settings withDifficulty(Difficulty difficulty) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }

    public Settings withAudio(AudioLevels audio) {
        return new Settings(language, cards, premium, speed, display, quality, audio, difficulty);
    }
}
