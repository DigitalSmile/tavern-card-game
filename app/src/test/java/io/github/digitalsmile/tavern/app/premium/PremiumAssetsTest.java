package io.github.digitalsmile.tavern.app.premium;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumAssetsTest {

    static final String MANIFEST = """
            {"schema": 2, "profiles": [], "cards": {
              "5": {"streams": {
                "board": {"file": "5-board.webm", "width": 270, "height": 388, "audio": false,
                          "poster": "posters/5-board.jpg"},
                "inspect": {"file": "5-inspect.webm", "width": 558, "height": 800, "audio": true,
                            "poster": "posters/5-inspect.jpg"}}, "placeholderArt": true},
              "6": {"streams": {
                "board": {"file": "6-board.webm", "width": 270, "height": 388, "audio": false, "poster": null}}},
              "7": {"streams": {
                "board": {"file": "7-board.webm", "width": 270, "height": 388, "audio": false, "poster": null}}}
            }}
            """;

    @Test
    void theBakeInTheDumpNamesTheStreamsThatAreThere(@TempDir Path dump) throws IOException {
        var dir = bake(dump);
        Files.delete(dir.resolve("7-board.webm"));

        var assets = PremiumAssets.in(dump);

        assertTrue(assets.present());
        assertEquals(Optional.of(dir.resolve("5-board.webm")), assets.board(5));
        assertEquals(Optional.of(dir.resolve("5-inspect.webm")), assets.inspect(5));
        assertEquals(Optional.of(dir.resolve("6-board.webm")), assets.board(6));
        assertEquals(Optional.empty(), assets.board(7), "named but not there");
        assertEquals(Optional.empty(), assets.board(8), "not baked");
    }

    @Test
    void aPlaceholderArtsStillIsItsInspectPoster(@TempDir Path dump) throws IOException {
        var dir = bake(dump);

        var assets = PremiumAssets.in(dump);

        assertEquals(Optional.of(dir.resolve("posters/5-inspect.jpg")), assets.placeholderStill(5));
        assertEquals(Optional.empty(), assets.placeholderStill(6), "real art");
    }

    @Test
    void noBakeOrABrokenOneIsNone(@TempDir Path dump) throws IOException {
        assertSame(PremiumAssets.NONE, PremiumAssets.in(dump));
        assertFalse(PremiumAssets.NONE.present());
        Files.createDirectories(dump.resolve(PremiumAssets.DIRECTORY));
        Files.writeString(dump.resolve(PremiumAssets.DIRECTORY).resolve("manifest.json"), "{not json");
        assertSame(PremiumAssets.NONE, PremiumAssets.in(dump));
    }

    static Path bake(Path dump) throws IOException {
        var dir = Files.createDirectories(dump.resolve(PremiumAssets.DIRECTORY));
        Files.createDirectories(dir.resolve("posters"));
        Files.writeString(dir.resolve("manifest.json"), MANIFEST);
        for (var file : new String[]{"5-board.webm", "5-inspect.webm", "6-board.webm", "7-board.webm",
                "posters/5-board.jpg", "posters/5-inspect.jpg"}) {
            Files.writeString(dir.resolve(file), "x");
        }
        return dir;
    }
}
