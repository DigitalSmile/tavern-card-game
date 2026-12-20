package io.github.digitalsmile.tavern.app.settings;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

/// Where the [Settings] live between runs (ADR 0048).
public interface SettingsStore {

    /// The stored settings, or the defaults when nothing was stored or it cannot be read.
    Settings load();

    /// Keeps `settings` for the next run; a store that cannot write forgets them quietly.
    void save(Settings settings);

    /// A store in memory, starting at `initial`: tests, and runs that must not touch the user's.
    static SettingsStore inMemory(Settings initial) {
        var held = new AtomicReference<>(Objects.requireNonNull(initial, "initial"));
        return new SettingsStore() {
            @Override
            public Settings load() {
                return held.get();
            }

            @Override
            public void save(Settings settings) {
                held.set(Objects.requireNonNull(settings, "settings"));
            }
        };
    }

    /// This store with `overrides` applied to what it loads (command line options for one run); saving
    /// goes through unchanged.
    default SettingsStore overriding(UnaryOperator<Settings> overrides) {
        var store = this;
        return new SettingsStore() {
            @Override
            public Settings load() {
                return overrides.apply(store.load());
            }

            @Override
            public void save(Settings settings) {
                store.save(settings);
            }
        };
    }
}
