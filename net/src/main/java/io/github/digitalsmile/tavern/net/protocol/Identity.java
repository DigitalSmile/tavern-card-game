package io.github.digitalsmile.tavern.net.protocol;

import java.util.Objects;
import java.util.UUID;

/// Who a person is to a host (game-flow 7.5): a display name and an id the player's game made once
/// and keeps. No accounts: the id is how a host knows the same person again, on a reconnect or a
/// Load.
///
/// @param name the display name: 1 to [#MAX_NAME] characters, no control characters, not blank
/// @param id   the locally made id
public record Identity(String name, UUID id) {

    /// The longest display name.
    public static final int MAX_NAME = 24;

    public Identity {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(id, "id");
        if (name.isBlank() || name.codePointCount(0, name.length()) > MAX_NAME
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("not a display name: '" + name + "'");
        }
    }

    /// A new identity of `name` with a random id.
    public static Identity create(String name) {
        return new Identity(name, UUID.randomUUID());
    }
}
