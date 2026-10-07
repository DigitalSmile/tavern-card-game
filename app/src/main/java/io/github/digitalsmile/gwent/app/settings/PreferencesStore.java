package io.github.digitalsmile.gwent.app.settings;

import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/// The [Settings] in the user's Java preferences (ADR 0048): one node, a value per setting, by name.
/// A value that no longer parses (a renamed constant) falls back to its default.
public final class PreferencesStore implements SettingsStore {

    private static final Logger LOG = LoggerFactory.getLogger(PreferencesStore.class);

    static final String LANGUAGE = "language";
    static final String CARDS = "cards";
    static final String PREMIUM = "premium";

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
        try {
            settings = settings.withLanguage(Language.parse(node.get(LANGUAGE, settings.language().code())));
        } catch (IllegalArgumentException e) {
            LOG.warn("ignoring the stored language: {}", e.getMessage());
        }
        try {
            settings = settings.withCards(CardStyle.parse(node.get(CARDS, settings.cards().word())));
        } catch (IllegalArgumentException e) {
            LOG.warn("ignoring the stored card style: {}", e.getMessage());
        }
        try {
            settings = settings.withPremium(PremiumPolicy.parse(node.get(PREMIUM, settings.premium().word())));
        } catch (IllegalArgumentException e) {
            LOG.warn("ignoring the stored premium policy: {}", e.getMessage());
        }
        return settings;
    }

    @Override
    public void save(Settings settings) {
        node.put(LANGUAGE, settings.language().code());
        node.put(CARDS, settings.cards().word());
        node.put(PREMIUM, settings.premium().word());
        try {
            node.flush();
        } catch (BackingStoreException e) {
            LOG.warn("cannot keep the settings: {}", e.getMessage());
        }
    }
}
