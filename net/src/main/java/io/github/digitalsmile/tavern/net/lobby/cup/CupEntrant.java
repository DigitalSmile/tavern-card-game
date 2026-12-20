package io.github.digitalsmile.tavern.net.lobby.cup;

import java.util.Objects;
import java.util.Optional;

/// One entrant of a multiplayer Cup as everyone sees it (ADR 0202): never a person's identity.
///
/// @param name      the person's display name, or the Character's English name
/// @param character the Character's id; empty for a person
/// @param out       whether a knockout put them out
public record CupEntrant(String name, Optional<String> character, boolean out) {

    public CupEntrant {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(character, "character");
    }
}
