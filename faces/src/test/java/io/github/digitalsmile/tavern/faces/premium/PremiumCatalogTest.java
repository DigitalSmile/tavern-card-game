package io.github.digitalsmile.tavern.faces.premium;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumCatalogTest {

    /// The shape `tavern-tools premium` writes (ADR 0016, ADR 0037): one card whole, one with a
    /// placeholder art and no poster, one that failed.
    static final String MANIFEST = """
            {
              "schema": 2,
              "profiles": [],
              "cards": {
                "112101": {
                  "artId": 1007,
                  "streams": {
                    "board": {"file": "112101-board.webm", "bytes": 10, "codec": "vp9", "width": 270,
                              "height": 388, "durationMs": 20017, "audio": false,
                              "poster": "posters/112101-board.jpg"},
                    "inspect": {"file": "112101-inspect.webm", "bytes": 20, "codec": "av1", "width": 558,
                                "height": 800, "durationMs": 20040, "audio": true,
                                "poster": "posters/112101-inspect.jpg"}
                  },
                  "alignment": null
                },
                "122105": {
                  "artId": 2000,
                  "streams": {
                    "board": {"file": "122105-board.webm", "bytes": 10, "codec": "vp9", "width": 270,
                              "height": 388, "durationMs": 20000, "audio": false, "poster": null}
                  },
                  "alignment": null,
                  "placeholderArt": true
                },
                "200001": {"artId": 1, "streams": {}, "alignment": null, "error": "ffmpeg failed"}
              }
            }
            """;

    @Test
    void readsTheStreamsAndPostersOfEveryCardBakedWithoutAnError() {
        var catalog = PremiumCatalog.of(JsonReader.parse(MANIFEST).asObject());

        assertEquals(2, catalog.size());
        var card = catalog.card(112101).orElseThrow();
        assertEquals(new PremiumStream("112101-board.webm", 270, 388, false, Optional.of("posters/112101-board.jpg")),
                card.board().orElseThrow());
        assertEquals(558, card.inspect().orElseThrow().width());
        assertTrue(card.inspect().orElseThrow().audio());
        assertFalse(card.placeholderArt());
        var placeholder = catalog.card(122105).orElseThrow();
        assertTrue(placeholder.placeholderArt());
        assertTrue(placeholder.inspect().isEmpty());
        assertEquals(Optional.empty(), placeholder.board().orElseThrow().poster());
        assertTrue(catalog.card(200001).isEmpty(), "a failed bake is not premium");
    }

    @Test
    void anotherSchemaIsRefused() {
        var old = JsonReader.parse("{\"schema\": 1, \"cards\": {}}").asObject();

        assertThrows(IllegalArgumentException.class, () -> PremiumCatalog.of(old));
    }

    @Test
    void noManifestIsAnEmptyCatalog(@TempDir Path dir) throws IOException {
        assertSame(PremiumCatalog.EMPTY, PremiumCatalog.read(dir.resolve(PremiumCatalog.MANIFEST)));

        Files.writeString(dir.resolve(PremiumCatalog.MANIFEST), MANIFEST);
        assertEquals(2, PremiumCatalog.read(dir.resolve(PremiumCatalog.MANIFEST)).size());
    }
}
