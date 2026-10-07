package io.github.digitalsmile.gwent.app.settings;

import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.render.quality.Tier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.function.Function;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/// The [Settings] in the user's Java preferences (ADR 0048): one node, a value per setting, by name.
/// A value that no longer parses (a renamed constant) falls back to its default.
public final class PreferencesStore implements SettingsStore {

    private static final Logger LOG = LoggerFactory.getLogger(PreferencesStore.class);

    static final String LANGUAGE = "language";
    static final String CARDS = "cards";
    static final String PREMIUM = "premium";
    static final String SPEED = "speed";
    static final String DISPLAY = "display";
    static final String QUALITY = "quality";
    static final String VOLUME = "volume-";
    static final String MUTE_UNFOCUSED = "mute-unfocused";

    private final Preferences node;

    public PreferencesStore(Preferences node) {
        this.node = Objects.requireNonNull(node, "node");
    }

    /// The game's node in the user's preferences.
    public static PreferencesStore user() {
        return new PreferencesStore(Preferences.userNodeForPackage(PreferencesStore.class));
    }

    @Override
    public Settings load() {
        var settings = Settings.DEFAULT;
        settings = settings.withLanguage(read(LANGUAGE, settings.language(), Language::code, Language::parse));
        settings = settings.withCards(read(CARDS, settings.cards(), CardStyle::word, CardStyle::parse));
        settings = settings.withPremium(read(PREMIUM, settings.premium(), PremiumPolicy::word, PremiumPolicy::parse));
        settings = settings.withSpeed(read(SPEED, settings.speed(), AnimationSpeed::word, AnimationSpeed::parse));
        settings = settings.withDisplay(read(DISPLAY, settings.display(), DisplayMode::word, DisplayMode::parse));
        settings = settings.withQuality(read(QUALITY, settings.quality(), Tier::word, Tier::parse));
        var audio = settings.audio();
        for (var bus : AudioBus.values()) {
            audio = audio.with(bus, read(VOLUME + bus.word(), audio.level(bus), String::valueOf, Integer::parseInt));
        }
        audio = audio.withMuteUnfocused(read(MUTE_UNFOCUSED, audio.muteUnfocused(), String::valueOf, PreferencesStore::bool));
        return settings.withAudio(audio);
    }

    @Override
    public void save(Settings settings) {
        node.put(LANGUAGE, settings.language().code());
        node.put(CARDS, settings.cards().word());
        node.put(PREMIUM, settings.premium().word());
        node.put(SPEED, settings.speed().word());
        node.put(DISPLAY, settings.display().word());
        node.put(QUALITY, settings.quality().word());
        for (var bus : AudioBus.values()) {
            node.put(VOLUME + bus.word(), String.valueOf(settings.audio().level(bus)));
        }
        node.put(MUTE_UNFOCUSED, String.valueOf(settings.audio().muteUnfocused()));
        try {
            node.flush();
        } catch (BackingStoreException e) {
            LOG.warn("cannot keep the settings: {}", e.getMessage());
        }
    }

    /// The value stored under `key`, or `fallback` when there is none or it does not parse.
    private <T> T read(String key, T fallback, Function<T, String> word, Function<String, T> parse) {
        try {
            return parse.apply(node.get(key, word.apply(fallback)));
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
