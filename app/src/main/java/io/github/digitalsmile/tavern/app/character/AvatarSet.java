package io.github.digitalsmile.tavern.app.character;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.render.board.art.BoardArtManifest;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Localized;
import io.github.digitalsmile.tavern.roster.character.Roster;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The Characters' avatars (ADR 0136; board-art.md section 7): the rings the art set's manifest lists
/// under `avatars`, each a 512 px square, bronze in the faction's enamel with the Tier as pips and
/// transparent outside the ring.
///
/// A Character's avatar is the one whose key is its id or, failing that, whose name is its English name
/// and title together: the owner's `jorulf-the-wolverine` is the roster's `jorulf`.
///
/// @param avatars the avatars whose picture is there, in the manifest's order
public record AvatarSet(List<Avatar> avatars) {

    /// No art set: no Character has an avatar.
    public static final AvatarSet EMPTY = new AvatarSet(List.of());

    /// The manifest's section.
    static final String SECTION = "avatars";

    /// One avatar of the manifest.
    ///
    /// @param key  its key, the Character's id as a rule
    /// @param name who it shows, in English
    /// @param file the picture
    public record Avatar(String key, String name, Path file) {
        public Avatar {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(file, "file");
        }
    }

    public AvatarSet {
        avatars = List.copyOf(avatars);
    }

    /// The avatars of the art set the game finds (`-Dtavern.art`, `TAVERN_ART`, `./assets-local/game`), none
    /// without one.
    ///
    /// @throws UncheckedIOException when the manifest is there and cannot be read
    public static AvatarSet locate() {
        try {
            var root = BoardArtManifest.locateRoot();
            return root.isPresent() ? read(root.get()) : EMPTY;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// The avatars in the art set at `root` whose picture is on disk; none when its manifest has no
    /// `avatars` section.
    ///
    /// @throws IOException when the manifest cannot be read
    public static AvatarSet read(Path root) throws IOException {
        var manifest = JsonReader.read(root.resolve(BoardArtManifest.FILE)).asObject();
        var section = manifest.find(SECTION);
        if (section.isEmpty()) {
            return EMPTY;
        }
        var avatars = new ArrayList<Avatar>();
        for (var value : section.get().asObject().array("items").values()) {
            var item = value.asObject();
            var file = root.resolve(item.string("file")).normalize();
            if (Files.isRegularFile(file)) {
                avatars.add(new Avatar(item.string("key"), item.string("name"), file));
            }
        }
        return new AvatarSet(avatars);
    }

    /// The picture of `character`'s avatar, if the set has one.
    public Optional<Path> of(CharacterProfile character) {
        var byKey = avatars.stream().filter(avatar -> avatar.key().equals(character.id())).findFirst();
        if (byKey.isPresent()) {
            return byKey.map(Avatar::file);
        }
        var name = character.name().in(Localized.ENGLISH);
        var full = name + " " + character.title().in(Localized.ENGLISH);
        return avatars.stream().filter(avatar -> avatar.name().equals(name) || avatar.name().equals(full))
                .findFirst().map(Avatar::file);
    }

    /// The pictures of `roster`'s avatars, each once, in its order: what the loading screen reads
    /// ahead.
    public List<Path> of(Roster roster) {
        return roster.all().stream().map(this::of).flatMap(Optional::stream).distinct().toList();
    }

    public boolean isEmpty() {
        return avatars.isEmpty();
    }
}
