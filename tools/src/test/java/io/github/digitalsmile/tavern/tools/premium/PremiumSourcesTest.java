package io.github.digitalsmile.tavern.tools.premium;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PremiumSourcesTest {

    static final String INDEX = """
            {"cards": {
              "200": {"artId": 20, "art": {"max": {"jpg": "art/max/20.jpg"}},
                      "premium": {"available": true, "files": {"mp4": "premium/200.mp4"}}},
              "100": {"artId": 10, "art": {},
                      "premium": {"available": true, "files": {"mp4": "premium/100.mp4"}}},
              "300": {"artId": 30, "premium": {"available": false}},
              "400": {"artId": 40, "premium": {"available": true, "files": {}}},
              "500": {"artId": 50}
            }}
            """;

    @Test
    void listsGrabbedPremiumVideosInCardOrder() {
        var dump = Path.of("dump");
        var sources = PremiumSources.parse(dump, JsonReader.parse(INDEX).asObject());
        assertEquals(List.of(
                new PremiumSource(100, 10, dump.resolve("premium/100.mp4"), Optional.empty()),
                new PremiumSource(200, 20, dump.resolve("premium/200.mp4"), Optional.of(dump.resolve("art/max/20.jpg")))),
                sources);
    }

    @Test
    void needsTheGrabbersIndex(@TempDir Path empty) {
        assertThrows(NoSuchFileException.class, () -> PremiumSources.read(empty));
    }
}
