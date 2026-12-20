package io.github.digitalsmile.tavern.tools.cues.voice;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VoiceCoverageTest {

    private static final String INDEX = """
            {"cards": {
              "1": {"voiceLines": [
                {"lineId": "A", "files": {"en": "audio/en/A.mp3", "ru": "audio/ru/A.mp3"}},
                {"lineId": "B", "files": {"en": "audio/en/B.mp3"}}]},
              "2": {"voiceLines": [{"lineId": "A", "files": {"en": "audio/en/A.mp3", "ru": "audio/ru/A.mp3"}}]},
              "3": {"voiceLines": []},
              "4": {}
            }}""";

    @Test
    void countsSharedLinesOnceAndChecksTheFiles(@TempDir Path dump) throws IOException {
        touch(dump, "audio/en/A.mp3", "audio/en/B.mp3", "audio/ru/A.mp3");
        Files.writeString(dump.resolve("index.json"), INDEX);

        var all = VoiceCoverage.read(dump, List.of("en", "ru"), Optional.empty());

        assertEquals(4, all.cards());
        assertEquals(List.of(3, 4), all.silent());
        assertEquals(2, all.lines());
        assertEquals(Map.of("en", 2, "ru", 1), all.filesByLocale());
        assertEquals(Map.of("en", 0, "ru", 1), all.missingByLocale());
    }

    @Test
    void aScopeLimitsTheCards(@TempDir Path dump) {
        var index = JsonReader.parse(INDEX).asObject();
        var scoped = VoiceCoverage.of(dump, index, List.of("en"), Optional.of(Set.of(2, 4)));
        assertEquals(2, scoped.cards());
        assertEquals(List.of(4), scoped.silent());
        assertEquals(1, scoped.lines());
        assertEquals(Map.of("en", 0), scoped.filesByLocale(), "no files on disk in this dump");
    }

    @Test
    void needsAnIndex(@TempDir Path dump) {
        assertThrows(NoSuchFileException.class, () -> VoiceCoverage.read(dump, List.of("en"), Optional.empty()));
    }

    private static void touch(Path root, String... files) throws IOException {
        for (var file : files) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, "x");
        }
    }
}
