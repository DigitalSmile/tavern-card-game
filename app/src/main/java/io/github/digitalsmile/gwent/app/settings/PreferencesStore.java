package io.github.digitalsmile.gwent.app.settings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/// The [Settings] in the user's Java preferences (ADR 0048): one node, a value per setting, by name
/// ([SettingsCodec]). Since ADR 0100 the Record keeps the settings, and this store is read once to
/// import them ([RecordSettingsStore]).
public final class PreferencesStore implements SettingsStore {

    private static final Logger LOG = LoggerFactory.getLogger(PreferencesStore.class);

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
        return SettingsCodec.read(key -> node.get(key, null));
    }

    @Override
    public void save(Settings settings) {
        SettingsCodec.write(settings).forEach(node::put);
        try {
            node.flush();
        } catch (BackingStoreException e) {
            LOG.warn("cannot keep the settings: {}", e.getMessage());
        }
    }
}
