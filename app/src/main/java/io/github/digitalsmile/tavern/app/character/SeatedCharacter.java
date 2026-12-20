package io.github.digitalsmile.tavern.app.character;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/// The Character across the table, as the match's HUD shows it (ADR 0136): its name and title in the
/// current language, under its avatar when the art set has one.
///
/// @param character who it is
/// @param avatar    its avatar's picture, if there is one
public record SeatedCharacter(CharacterProfile character, Optional<Path> avatar) {

    public SeatedCharacter {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(avatar, "avatar");
    }

    /// `character` with its avatar from `avatars`.
    public static SeatedCharacter of(CharacterProfile character, AvatarSet avatars) {
        return new SeatedCharacter(character, avatars.of(character));
    }
}
