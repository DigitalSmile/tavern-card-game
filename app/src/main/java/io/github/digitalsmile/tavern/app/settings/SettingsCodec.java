package io.github.digitalsmile.tavern.app.settings;

import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.render.quality.Tier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/// The [Settings] as names and values (ADR 0048, ADR 0100): how the Java preferences kept them, and
/// how the Record keeps them now. A value that no longer parses (a renamed constant) falls back to
/// its default, and a name the game does not know is ignored.
public final class SettingsCodec {

    private static final Logger LOG = LoggerFactory.getLogger(SettingsCodec.class);

    static final String LANGUAGE = "language";
    static final String CARDS = "cards";
    static final String PREMIUM = "premium";
    static final String SPEED = "speed";
    static final String DISPLAY = "display";
    static final String QUALITY = "quality";
    static final String DIFFICULTY = "difficulty";
    static final String VOLUME = "volume-";
    static final String MUTE_UNFOCUSED = "mute-unfocused";

    private SettingsCodec() {
    }

    /// Every setting by its name.
    public static Map<String, String> write(Settings settings) {
        var values = new TreeMap<String, String>();
        values.put(LANGUAGE, settings.language().code());
        values.put(CARDS, settings.cards().word());
        values.put(PREMIUM, settings.premium().word());
        values.put(SPEED, settings.speed().word());
        values.put(DISPLAY, settings.display().word());
        values.put(QUALITY, settings.quality().word());
        values.put(DIFFICULTY, settings.difficulty().word());
        for (var bus : AudioBus.values()) {
            values.put(VOLUME + bus.word(), String.valueOf(settings.audio().level(bus)));
        }
        values.put(MUTE_UNFOCUSED, String.valueOf(settings.audio().muteUnfocused()));
        return values;
    }

    /// The settings `stored` names; a missing or broken value is its default's.
    public static Settings read(Function<String, String> stored) {
        var settings = Settings.DEFAULT;
        settings = settings.withLanguage(read(stored, LANGUAGE, settings.language(), Language::parse));
        settings = settings.withCards(read(stored, CARDS, settings.cards(), CardStyle::parse));
        settings = settings.withPremium(read(stored, PREMIUM, settings.premium(), PremiumPolicy::parse));
        settings = settings.withSpeed(read(stored, SPEED, settings.speed(), AnimationSpeed::parse));
        settings = settings.withDisplay(read(stored, DISPLAY, settings.display(), DisplayMode::parse));
        settings = settings.withQuality(read(stored, QUALITY, settings.quality(), Tier::parse));
        settings = settings.withDifficulty(read(stored, DIFFICULTY, settings.difficulty(), Difficulty::parse));
        var audio = settings.audio();
        for (var bus : AudioBus.values()) {
            audio = audio.with(bus, read(stored, VOLUME + bus.word(), audio.level(bus), Integer::parseInt));
        }
        audio = audio.withMuteUnfocused(read(stored, MUTE_UNFOCUSED, audio.muteUnfocused(), SettingsCodec::bool));
        return settings.withAudio(audio);
    }

    /// The settings of `stored`.
    public static Settings read(Map<String, String> stored) {
        return read(stored::get);
    }

    private static <T> T read(Function<String, String> stored, String key, T fallback, Function<String, T> parse) {
        var text = stored.apply(key);
        if (text == null) {
            return fallback;
        }
        try {
            return parse.apply(text);
        } catch (IllegalArgumentException e) {
            LOG.warn("ignoring the stored {}: {}", key, e.getMessage());
            return fallback;
        }
    }

    private static boolean bool(String text) {
        return switch (text) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("not a boolean: " + text);
        };
    }
}
