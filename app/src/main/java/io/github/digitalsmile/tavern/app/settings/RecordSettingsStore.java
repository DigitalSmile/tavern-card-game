package io.github.digitalsmile.tavern.app.settings;

import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.Loaded.Missing;
import io.github.digitalsmile.tavern.profile.store.Loaded.Unreadable;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.profile.store.ProfileStoreException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;

/// The [Settings] in the player's Record (game-flow glossary, ADR 0100), the profile file's `record`.
///
/// The first time the Record has none, the settings of the old store (the Java preferences of ADR
/// 0048) are imported into it, once; from then on the old store is never read. An unreadable profile
/// is never written: its settings are the old store's, and changes are not kept. A store that does
/// not write (a run that must not touch the profile) reads the same way and keeps nothing.
public final class RecordSettingsStore implements SettingsStore {

    private static final Logger LOG = LoggerFactory.getLogger(RecordSettingsStore.class);

    private final ProfileStore profiles;
    private final SettingsStore legacy;
    private final boolean writes;
    /// The settings last read or kept: only this store changes them.
    private Optional<Settings> known = Optional.empty();

    /// @param profiles where the Record is
    /// @param legacy   where the settings were before
    /// @param writes   whether it keeps anything: importing, and saving
    public RecordSettingsStore(ProfileStore profiles, SettingsStore legacy, boolean writes) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.legacy = Objects.requireNonNull(legacy, "legacy");
        this.writes = writes;
    }

    @Override
    public synchronized Settings load() {
        if (known.isPresent()) {
            return known.get();
        }
        var stored = switch (profiles.load()) {
            case Found(var profile) -> profile.record().settings().map(SettingsCodec::read);
            case Missing _ -> Optional.<Settings>empty();
            case Unreadable(var reason) -> {
                LOG.warn("the settings come from the old store while the profile cannot be read: {}", reason);
                yield Optional.of(legacy.load());
            }
        };
        if (stored.isPresent()) {
            known = stored;
            return stored.get();
        }
        var imported = legacy.load();
        LOG.info("importing the settings into the Record");
        keep(imported);
        known = Optional.of(imported);
        return imported;
    }

    @Override
    public synchronized void save(Settings settings) {
        Objects.requireNonNull(settings, "settings");
        known = Optional.of(settings);
        keep(settings);
    }

    private void keep(Settings settings) {
        if (!writes) {
            return;
        }
        try {
            profiles.update(profile -> profile.withRecord(profile.record().withSettings(SettingsCodec.write(settings))));
        } catch (ProfileStoreException e) {
            LOG.warn("cannot keep the settings: {}", e.getMessage());
        }
    }
}
