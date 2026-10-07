package io.github.digitalsmile.gwent.app.settings;

import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsStoreTest {

    private Preferences node;

    @BeforeEach
    void node() {
        node = Preferences.userRoot().node("gwent-test-" + UUID.randomUUID());
    }

    @AfterEach
    void removeNode() throws BackingStoreException {
        node.removeNode();
    }

    @Test
    void aStoreInMemoryKeepsWhatItIsGiven() {
        var store = SettingsStore.inMemory(Settings.DEFAULT);
        assertEquals(Settings.DEFAULT, store.load());
        store.save(new Settings(Language.RUSSIAN, CardStyle.SIMPLE));
        assertEquals(Language.RUSSIAN, store.load().language());
        assertEquals(CardStyle.SIMPLE, store.load().cards());
    }

    @Test
    void overridesApplyToWhatIsLoadedNotToWhatIsSaved() {
        var stored = SettingsStore.inMemory(Settings.DEFAULT);
        var store = stored.overriding(settings -> settings.withLanguage(Language.RUSSIAN));
        assertEquals(Language.RUSSIAN, store.load().language());
        assertEquals(Language.ENGLISH, stored.load().language());
        store.save(Settings.DEFAULT.withLanguage(Language.RUSSIAN));
        assertEquals(Language.RUSSIAN, stored.load().language());
    }

    @Test
    void preferencesKeepTheLanguageBetweenRuns() {
        assertEquals(Settings.DEFAULT, new PreferencesStore(node).load(), "nothing stored yet");
        new PreferencesStore(node).save(new Settings(Language.RUSSIAN, CardStyle.SIMPLE, PremiumPolicy.FOCUSED));
        assertEquals(new Settings(Language.RUSSIAN, CardStyle.SIMPLE, PremiumPolicy.FOCUSED),
                new PreferencesStore(node).load());
    }

    @Test
    void anUnreadableValueFallsBackToTheDefault() {
        node.put(PreferencesStore.LANGUAGE, "klingon");
        node.put(PreferencesStore.CARDS, "holographic");
        node.put(PreferencesStore.PREMIUM, "sometimes");
        assertEquals(Settings.DEFAULT, new PreferencesStore(node).load());
    }
}
