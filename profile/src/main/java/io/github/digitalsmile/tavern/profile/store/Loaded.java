package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.profile.Profile;

import java.util.Objects;

/// What a [ProfileStore] found.
public sealed interface Loaded {

    /// No profile yet: a new player.
    record Missing() implements Loaded {
    }

    /// The stored profile.
    record Found(Profile profile) implements Loaded {
        public Found {
            Objects.requireNonNull(profile, "profile");
        }
    }

    /// A profile is there but cannot be read (damaged, or written by a newer game). It is never
    /// overwritten unless [ProfileStore#setAside] moved it out of the way first.
    record Unreadable(String reason) implements Loaded {
        public Unreadable {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
