package io.github.digitalsmile.gwent.profile.store;

import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.Loaded.Missing;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/// Where the [Profile] lives between runs (ADR 0075).
public interface ProfileStore {

    /// The stored profile, or why there is none.
    Loaded load();

    /// Keeps `profile` for the next run.
    ///
    /// @throws ProfileStoreException when it cannot be written, or an unreadable profile is in the way
    void save(Profile profile);

    /// Moves an unreadable profile aside so that a new one can be saved; nothing to do by default.
    ///
    /// @return a description of where it went, for the player
    default String setAside() {
        return "";
    }

    /// A store in memory, empty at first: tests, and runs that must not touch the player's profile.
    static ProfileStore inMemory() {
        var held = new AtomicReference<Profile>();
        return new ProfileStore() {
            @Override
            public Loaded load() {
                var profile = held.get();
                return profile == null ? new Missing() : new Found(profile);
            }

            @Override
            public void save(Profile profile) {
                held.set(Objects.requireNonNull(profile, "profile"));
            }
        };
    }
}
