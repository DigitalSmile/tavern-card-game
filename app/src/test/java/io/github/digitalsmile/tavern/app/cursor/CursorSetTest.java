package io.github.digitalsmile.tavern.app.cursor;

import dev.goldberry.image.Image;
import dev.goldberry.render.Cursor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The owner's cursors (ADR 0135): read with their sizes and hotspots, each a Goldberry shape.
class CursorSetTest {

    @TempDir
    Path root;

    private void manifest(int schema) throws IOException {
        for (var size : new int[]{32, 64}) {
            Files.write(root.resolve("pointer-" + size + ".png"), new byte[]{1});
            Files.write(root.resolve("not-allowed-" + size + ".png"), new byte[]{1});
        }
        Files.write(root.resolve("wait-32.png"), new byte[]{1});
        Files.writeString(root.resolve(CursorSet.FILE), """
                {"schema": %d, "sizes": [32, 64], "cursors": [
                  {"name": "pointer", "css": "pointer", "hotspot": {"32": [11, 2], "64": [22, 2]}},
                  {"name": "not-allowed", "css": "not-allowed", "hotspot": {"32": [16, 16], "64": [31, 31]}},
                  {"name": "wait", "css": "wait", "hotspot": {"32": [15, 16], "64": [31, 32]}}]}""".formatted(schema));
    }

    @Test
    void theShapesAreReadWithTheirSizesAndHotspotsAndAShapeMissingAPictureIsLeftOut() throws IOException {
        manifest(1);
        var set = CursorSet.read(root);
        assertEquals(2, set.cursors().size(), "wait has no 64 px picture");
        var pointer = set.cursor(Cursor.POINTER).orElseThrow();
        assertEquals(new CursorSet.Hotspot(22, 2), pointer.hotspots().get(64));
        assertEquals(root.resolve("pointer-32.png"), pointer.files().get(32));
        assertTrue(set.cursor(Cursor.NOT_ALLOWED).isPresent(), "the CSS keyword is Goldberry's shape");
        assertEquals(32, pointer.size(24));
        assertEquals(64, pointer.size(48), "the smallest at least as large");
        assertEquals(64, pointer.size(200), "else the largest");
    }

    /// A square picture `size` pixels wide, as PNG bytes.
    private static byte[] png(int size) {
        return Image.ofArgb(size, size, new int[size * size]).encodePng();
    }

    @Test
    void everySizeOfEveryShapeIsHandedToGoldberryWithItsHotspot() throws IOException {
        // given: pointer drawn at 32 and 64 pixels
        Files.write(root.resolve("pointer-32.png"), png(32));
        Files.write(root.resolve("pointer-64.png"), png(64));
        Files.writeString(root.resolve(CursorSet.FILE), """
                {"schema": 1, "cursors": [
                  {"name": "pointer", "css": "pointer", "hotspot": {"64": [22, 2], "32": [11, 2]}}]}""");
        // when
        var images = CursorSet.read(root).images();
        // then: both sizes, smallest first (the shape at 100%), each with its own hotspot
        assertEquals(List.of(32, 64), images.stream().map(image -> image.picture().width()).toList());
        assertEquals(List.of(Cursor.POINTER, Cursor.POINTER), images.stream().map(image -> image.shape()).toList());
        assertEquals(22, images.get(1).hotX());
        assertEquals(2, images.get(1).hotY());
    }

    @Test
    void aHotspotOutsideItsPictureIsRefused() throws IOException {
        Files.write(root.resolve("pointer-32.png"), png(32));
        Files.writeString(root.resolve(CursorSet.FILE), """
                {"schema": 1, "cursors": [{"name": "pointer", "css": "pointer", "hotspot": {"32": [40, 2]}}]}""");
        var set = CursorSet.read(root);
        assertThrows(IllegalArgumentException.class, set::images);
    }

    @Test
    void anotherSchemaIsRefusedAndNoFolderIsNone() throws IOException {
        manifest(2);
        assertThrows(IllegalArgumentException.class, () -> CursorSet.read(root));
        assertTrue(CursorSet.locate(Map.of(CursorSet.PROPERTY, root.resolve("nothing").toString())::get, _ -> null, root)
                .isEmpty());
    }

    @Test
    void thePrivateCursorSetTakesPrecedenceOverTheLegacyFolder() throws IOException {
        var checkout = Files.createDirectory(root.resolve("checkout"));
        assertTrue(CursorSet.locate(_ -> null, _ -> null, checkout).isEmpty());
        var manifest = "{\"schema\": 1, \"cursors\": []}";
        var legacy = Files.createDirectories(checkout.resolve("assets/cursors"));
        Files.writeString(legacy.resolve(CursorSet.FILE), manifest);
        assertEquals(legacy, CursorSet.locate(_ -> null, _ -> null, checkout).orElseThrow().root());

        var local = Files.createDirectories(checkout.resolve("assets-local/cursors"));
        Files.writeString(local.resolve(CursorSet.FILE), manifest);
        assertEquals(local, CursorSet.locate(_ -> null, _ -> null, checkout).orElseThrow().root());
        var module = Files.createDirectory(checkout.resolve("app"));
        assertEquals(local, CursorSet.locate(_ -> null, _ -> null, module).orElseThrow().root().normalize());
    }

    @Test
    void theRepositorysNineCursorsAreThereAtEverySize() throws IOException {
        var found = CursorSet.locate();
        assumeTrue(found.isPresent(), "no optional cursor set");
        var set = found.get();
        assertEquals(9, set.cursors().size());
        for (var cursor : set.cursors()) {
            assertEquals(4, cursor.files().size(), cursor.shape().toString());
            cursor.hotspots().forEach((size, at) -> assertTrue(at.x() >= 0 && at.x() < size && at.y() >= 0
                    && at.y() < size, cursor.shape() + " at " + size + ": " + at));
        }
        for (var shape : new Cursor[]{Cursor.DEFAULT, Cursor.POINTER, Cursor.GRAB, Cursor.GRABBING, Cursor.CROSSHAIR,
                Cursor.PROGRESS}) {
            assertTrue(set.cursor(shape).isPresent(), "the board's " + shape);
        }
        assertEquals(36, set.images().size(), "nine shapes at four sizes, each decoded with its hotspot inside");
    }
}
