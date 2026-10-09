package io.github.digitalsmile.gwent.app.character;

import io.github.digitalsmile.gwent.render.board.art.BoardArtManifest;
import io.github.digitalsmile.gwent.roster.character.Roster;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The Characters' avatars from the art set's manifest (ADR 0136).
class AvatarSetTest {

    @TempDir
    Path root;

    private void manifest(String... files) throws IOException {
        Files.createDirectories(root.resolve("avatars"));
        for (var file : files) {
            Files.write(root.resolve(file), new byte[]{1});
        }
        Files.writeString(root.resolve(BoardArtManifest.FILE), """
                {"schema": 1, "boards": [], "avatars": {"size": [512, 512], "items": [
                  {"key": "zyvik", "name": "Zyvik", "file": "avatars/zyvik.png"},
                  {"key": "jorulf-the-wolverine", "name": "Jorulf the Wolverine", "file": "avatars/jorulf.png"},
                  {"key": "stjepan", "name": "Stjepan", "file": "avatars/stjepan.png"}]}}""");
    }

    @Test
    void aCharactersAvatarIsTheOneOfItsIdElseOfItsFullName() throws IOException {
        manifest("avatars/zyvik.png", "avatars/jorulf.png");
        var avatars = AvatarSet.read(root);
        var roster = Roster.standard();
        assertEquals(Optional.of(root.resolve("avatars/zyvik.png")), avatars.of(roster.find("zyvik").orElseThrow()));
        assertEquals(Optional.of(root.resolve("avatars/jorulf.png")), avatars.of(roster.find("jorulf").orElseThrow()),
                "Jorulf and his title, the Wolverine");
        assertEquals(Optional.empty(), avatars.of(roster.find("stjepan").orElseThrow()), "his picture is not there");
        assertEquals(Optional.empty(), avatars.of(roster.find("aldert-geert").orElseThrow()), "none listed");
    }

    @Test
    void theRosterReadsEachOfItsAvatarsOnceInItsOrder() throws IOException {
        manifest("avatars/zyvik.png", "avatars/jorulf.png", "avatars/stjepan.png");
        var avatars = AvatarSet.read(root);
        assertEquals(3, avatars.avatars().size());
        assertEquals(List.of(root.resolve("avatars/stjepan.png"), root.resolve("avatars/zyvik.png"),
                root.resolve("avatars/jorulf.png")), avatars.of(Roster.standard()));
    }

    @Test
    void aManifestWithoutAvatarsHasNone() throws IOException {
        Files.writeString(root.resolve(BoardArtManifest.FILE), "{\"schema\": 1, \"boards\": []}");
        var avatars = AvatarSet.read(root);
        assertTrue(avatars.isEmpty());
        assertEquals(Optional.empty(), avatars.of(Roster.standard().all().getFirst()));
        assertEquals(List.of(), avatars.of(Roster.standard()));
    }

    @Test
    void theRepositorysArtSetHasAnAvatarForEveryCharacter() throws IOException {
        var art = Path.of(System.getProperty(BoardArtManifest.PROPERTY, "../assets-local/game"));
        assumeTrue(Files.isRegularFile(art.resolve(BoardArtManifest.FILE)), "no art set at " + art);
        var avatars = AvatarSet.read(art);
        var roster = Roster.standard();
        for (var character : roster.all()) {
            assertTrue(avatars.of(character).isPresent(), character.id());
        }
        assertEquals(roster.all().size(), avatars.of(roster).size(), "each a picture of its own");
    }
}
