package io.github.digitalsmile.gwent.render.board.art;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    }

    @Test
    void theRepositorysArtSetHasEveryBoard() throws IOException {
        var art = Path.of(System.getProperty(BoardArtManifest.PROPERTY, "../assets-local/game"));
        assumeTrue(Files.isRegularFile(art.resolve(BoardArtManifest.FILE)), "no art set at " + art);
        var manifest = BoardArtManifest.read(art);
        assertEquals(BoardKey.values().length, manifest.boards().size());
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
