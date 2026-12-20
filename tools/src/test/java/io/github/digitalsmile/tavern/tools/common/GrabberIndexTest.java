package io.github.digitalsmile.tavern.tools.common;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrabberIndexTest {

    @TempDir
    Path dump;

    @Test
    void theIndexIsReadBelowTheDump() throws IOException {
        Files.writeString(dump.resolve(GrabberIndex.FILE), "{\"cards\": {\"1\": {}}}");

        assertTrue(GrabberIndex.read(dump).object("cards").has("1"));
    }

    @Test
    void withoutAnIndexTheGrabberHasNotRun() {
        var error = assertThrows(NoSuchFileException.class, () -> GrabberIndex.read(dump));

        assertTrue(error.getMessage().contains("run tavern-tools grab first"), error.getMessage());
    }

    @Test
    void aPremiumVideoIsTheMp4OfAnAvailablePremium() {
        var grabbed = JsonReader.parse("""
                {"premium": {"available": true, "files": {"mp4": "premium/1.mp4", "webm": "premium/1.webm"}}}
                """).asObject();
        var none = JsonReader.parse("{\"premium\": {\"available\": false, \"files\": {\"mp4\": \"premium/2.mp4\"}}}")
                .asObject();
        var webmOnly = JsonReader.parse("{\"premium\": {\"available\": true, \"files\": {\"webm\": \"premium/3.webm\"}}}")
                .asObject();

        assertEquals(Optional.of("premium/1.mp4"), GrabberIndex.premiumVideo(grabbed));
        assertEquals(Optional.empty(), GrabberIndex.premiumVideo(none));
        assertEquals(Optional.empty(), GrabberIndex.premiumVideo(webmOnly));
        assertEquals(Optional.empty(), GrabberIndex.premiumVideo(JsonReader.parse("{}").asObject()));
    }
}
