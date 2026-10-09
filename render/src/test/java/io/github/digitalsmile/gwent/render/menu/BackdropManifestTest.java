package io.github.digitalsmile.gwent.render.menu;

import io.github.digitalsmile.gwent.render.board.art.BoardArtManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The menus' backdrops in the art set (ADR 0129).
class BackdropManifestTest {

    @TempDir
    Path root;

    @Test
    void theBackdropsWithTheirPictureAndMaskAreReadInOrder() throws IOException {
        manifest(1, "tavern", "camp", "salon");
        files("tavern", "salon");
        Files.write(root.resolve("menu/camp.jpg"), new byte[]{1});
        var manifest = BackdropManifest.read(root).orElseThrow();
        assertEquals(List.of("tavern", "salon"), manifest.backdrops().stream().map(Backdrop::key).toList(),
                "the camp has no mask");
        assertEquals(root.resolve("menu/tavern.jpg"), manifest.backdrops().getFirst().picture());
        assertEquals(root.resolve("menu/tavern-mask.png"), manifest.backdrops().getFirst().mask());
        assertEquals("Name of tavern", manifest.backdrops().getFirst().name());
    }

    @Test
    void noManifestOrNoWholeBackdropIsNoneAndAnotherSchemaIsRefused() throws IOException {
        assertTrue(BackdropManifest.read(root).isEmpty());
        manifest(1, "tavern");
        assertTrue(BackdropManifest.read(root).isEmpty(), "its files are missing");
        manifest(2, "tavern");
        assertThrows(IllegalArgumentException.class, () -> BackdropManifest.read(root));
    }

    @Test
    void theRepositorysArtSetHasTheFourBackdrops() throws IOException {
        var art = Path.of(System.getProperty(BoardArtManifest.PROPERTY, "../assets-local/game"));
        assumeTrue(Files.isRegularFile(art.resolve(BoardArtManifest.FILE)), "no art set at " + art);
        var manifest = BackdropManifest.read(art).orElseThrow();
        assertEquals(List.of("tavern-at-night", "war-camp-at-dusk", "travellers-camp-at-dawn", "ducal-palace-salon"),
                manifest.backdrops().stream().map(Backdrop::key).toList());
    }

    private void manifest(int schema, String... keys) throws IOException {
        var entries = new StringBuilder();
        for (var key : keys) {
            entries.append(entries.isEmpty() ? "" : ",").append("""
                    {"key": "%s", "name": "Name of %s", "picture": "%s.jpg", "mask": "%s-mask.png"}"""
                    .formatted(key, key, key, key));
        }
        Files.createDirectories(root.resolve(BackdropManifest.FOLDER));
        Files.writeString(root.resolve("menu").resolve(BackdropManifest.FILE),
                "{\"schema\": " + schema + ", \"backdrops\": [" + entries + "]}");
    }

    private void files(String... keys) throws IOException {
        for (var key : keys) {
            Files.write(root.resolve("menu").resolve(key + ".jpg"), new byte[]{1});
            Files.write(root.resolve("menu").resolve(key + "-mask.png"), new byte[]{1});
        }
    }
}
