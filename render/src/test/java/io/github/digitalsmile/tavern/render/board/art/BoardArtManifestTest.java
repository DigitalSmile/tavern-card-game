package io.github.digitalsmile.tavern.render.board.art;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class BoardArtManifestTest {

    @TempDir
    Path root;

    @Test
    void aBoardWithAllItsPicturesIsReadWithItsTile() throws IOException {
        manifest(board("nilfgaard", "0.22") + "," + board("monsters", null));
        pictures("nilfgaard");
        pictures("monsters");
        var manifest = BoardArtManifest.read(root);
        var nilfgaard = manifest.board(BoardKey.NILFGAARD).orElseThrow();
        assertEquals(root.resolve("boards/nilfgaard/ground.png"), nilfgaard.ground());
        assertEquals(root.resolve("boards/nilfgaard/frame-normal.png"), nilfgaard.frameNormal());
        assertEquals(0.22f, nilfgaard.frameTile(), 1e-6f);
        assertEquals(BoardArtManifest.DEFAULT_TILE, manifest.board(BoardKey.MONSTERS).orElseThrow().frameTile(), 1e-6f);
    }

    @Test
    void aBoardMissingAPictureOrUnknownIsLeftOut() throws IOException {
        manifest(board("skellige", "0.22") + "," + board("atlantis", "0.22"));
        pictures("skellige");
        Files.delete(root.resolve("boards/skellige/frame.png"));
        assertTrue(BoardArtManifest.read(root).boards().isEmpty());
    }

    @Test
    void theTableObjectsAreReadWhenTheirPicturesAreThere() throws IOException {
        var entries = new StringBuilder();
        Files.createDirectories(root.resolve("table"));
        for (var picture : TablePicture.values()) {
            entries.append(entries.isEmpty() ? "" : ",").append("{\"key\": \"").append(picture.key())
                    .append("\", \"file\": \"table/").append(picture.key()).append(".png\", \"width\": 512}");
            Files.write(root.resolve("table").resolve(picture.key() + ".png"), new byte[]{1});
        }
        Files.writeString(root.resolve(BoardArtManifest.FILE), "{\"schema\": 1, \"boards\": [], \"table\": [" + entries + "]}");
        var manifest = BoardArtManifest.read(root);
        assertTrue(manifest.hasTable());
        assertEquals(root.resolve("table/coin-blue.png"), manifest.table().get(TablePicture.COIN_NEAR));
        Files.delete(root.resolve("table/crown-lit.png"));
        assertFalse(BoardArtManifest.read(root).hasTable(), "all or none");
        manifest(board("nilfgaard", "0.22"));
        assertTrue(BoardArtManifest.read(root).table().isEmpty(), "a manifest without a table");
    }

    @Test
    void anotherSchemaIsRefused() throws IOException {
        Files.writeString(root.resolve(BoardArtManifest.FILE), "{\"schema\": 2, \"boards\": []}");
        assertThrows(IllegalArgumentException.class, () -> BoardArtManifest.read(root));
    }

    @Test
    void theArtIsFoundWhereThePropertyNamesIt() throws IOException {
        manifest(board("nilfgaard", "0.22"));
        pictures("nilfgaard");
        var properties = Map.of(BoardArtManifest.PROPERTY, root.toString());
        assertTrue(BoardArtManifest.locate(properties::get, _ -> null).orElseThrow().board(BoardKey.NILFGAARD).isPresent());
        var environment = Map.of(BoardArtManifest.ENVIRONMENT, root.toString());
        assertTrue(BoardArtManifest.locate(_ -> null, environment::get).isPresent());
        var nowhere = Map.of(BoardArtManifest.PROPERTY, root.resolve("missing").toString());
        assertTrue(BoardArtManifest.locate(nowhere::get, _ -> null).isEmpty());
        // ADR 0127: the UI kit finds the same folder.
        assertEquals(Optional.of(root), BoardArtManifest.locateRoot(properties::get, _ -> null, root));
        assertTrue(BoardArtManifest.locateRoot(nowhere::get, _ -> null, root).isEmpty());
    }

    @Test
    void thePrivateArtSetTakesPrecedenceOverTheLegacyFolder() throws IOException {
        var checkout = Files.createDirectory(root.resolve("checkout"));
        assertTrue(BoardArtManifest.locateRoot(_ -> null, _ -> null, checkout).isEmpty());
        var legacy = Files.createDirectories(checkout.resolve("assets/game"));
        Files.createFile(legacy.resolve(BoardArtManifest.FILE));
        assertEquals(Optional.of(legacy), BoardArtManifest.locateRoot(_ -> null, _ -> null, checkout));

        var local = Files.createDirectories(checkout.resolve("assets-local/game"));
        Files.createFile(local.resolve(BoardArtManifest.FILE));
        assertEquals(Optional.of(local), BoardArtManifest.locateRoot(_ -> null, _ -> null, checkout));
        var module = Files.createDirectory(checkout.resolve("app"));
        assertEquals(local, BoardArtManifest.locateRoot(_ -> null, _ -> null, module).orElseThrow().normalize());
    }

    @Test
    void theRepositorysArtSetHasEveryBoard() throws IOException {
        var art = BoardArtManifest.locate();
        assumeTrue(art.isPresent(), "no art set");
        var manifest = art.orElseThrow();
        assertEquals(BoardKey.values().length, manifest.boards().size());
        assertTrue(manifest.hasTable(), "every table object");
        for (var board : manifest.boards().values()) {
            assertTrue(board.frameTile() == 0.22f || board.frameTile() == 0.88f, board.key() + ": " + board.frameTile());
        }
    }

    private void manifest(String boards) throws IOException {
        Files.writeString(root.resolve(BoardArtManifest.FILE), "{\"schema\": 1, \"note\": \"a test\", \"boards\": [" + boards + "]}");
    }

    private static String board(String key, String tile) {
        var dir = "boards/" + key + "/";
        return """
                {"key": "%s", "ground": {"file": "%sground.png", "normal": "%sground-normal.png", "size": [4, 2]},
                 "frame": {"file": "%sframe.png", "normal": "%sframe-normal.png"%s}}"""
                .formatted(key, dir, dir, dir, dir, tile == null ? "" : ", \"tile_units\": " + tile);
    }

    private void pictures(String key) throws IOException {
        var dir = Files.createDirectories(root.resolve("boards").resolve(key));
        for (var name : new String[]{"ground.png", "ground-normal.png", "frame.png", "frame-normal.png"}) {
            Files.write(dir.resolve(name), new byte[]{1});
        }
    }
}
