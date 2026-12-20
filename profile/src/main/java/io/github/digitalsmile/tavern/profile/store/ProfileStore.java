package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.Loaded.Missing;
import io.github.digitalsmile.tavern.profile.store.Loaded.Unreadable;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

/// Where the [Profile] lives between runs (ADR 0075).
public interface ProfileStore {

    /// The stored profile, or why there is none.
    Loaded load();

    /// Keeps `profile` for the next run.
    ///
    /// @throws ProfileStoreException when it cannot be written, or an unreadable profile is in the way
    void save(Profile profile);

    /// Changes the stored profile by `change` and keeps the result: a missing profile changes from an
    /// [Profile#empty()] one. Each part of the game changes only its own part of the profile this way,
    /// so none overwrites another's newer change with an older copy (ADR 0100).
    ///
    /// @return the profile kept
    /// @throws ProfileStoreException when an unreadable profile is in the way, or it cannot be written
    default Profile update(UnaryOperator<Profile> change) {
        var current = switch (load()) {
            case Found(var found) -> found;
            case Missing _ -> Profile.empty();
            case Unreadable(var reason) -> throw new ProfileStoreException(
                    "an unreadable profile is in the way, set it aside first: " + reason);
        };
        var next = Objects.requireNonNull(change.apply(current), "changed profile");
        save(next);
        return next;
    }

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
