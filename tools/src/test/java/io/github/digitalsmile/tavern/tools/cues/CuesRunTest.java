package io.github.digitalsmile.tavern.tools.cues;

import io.github.digitalsmile.tavern.audio.cue.Bus;
import io.github.digitalsmile.tavern.audio.cue.CueMap;
import io.github.digitalsmile.tavern.audio.cue.CueSlot;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CuesRunTest {

    @Test
    void theBundledDraftHasNoErrors(@TempDir Path dump) throws IOException {
        Files.writeString(dump.resolve("index.json"), """
                {"cards": {"1": {"voiceLines": [{"lineId": "A", "files": {"en": "audio/en/A.mp3"}}]}, "2": {}}}""");
        var out = new ByteArrayOutputStream();
        int exit = new CuesRun(new CuesConfig(Optional.empty(), dump.resolve("audio-pack"), dump, Optional.empty()),
                new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(0, exit, log);
        assertTrue(log.contains("88 cues, 0 with files, 88 without"), log);
        assertTrue(log.contains("not found"), log);
        assertTrue(log.contains("Voice lines (every grabbed card): 2 cards, 1 without a line, 1 distinct lines"), log);
        assertTrue(log.contains("en: 0 files, 1 missing"), log);
    }

    @Test
    void aMapMissingACueFails(@TempDir Path dir) throws IOException {
        var slots = new ArrayList<>(CueMap.bundled().slots());
        slots.removeIf(s -> s.id().equals("pass"));
        slots.add(new CueSlot("pass.loud", Bus.SFX, 1, false, List.of()));
        var file = dir.resolve("map.json");
        Files.writeString(file, JsonWriter.pretty(new CueMap(slots, List.of("en")).json()));
        var out = new ByteArrayOutputStream();
        int exit = new CuesRun(new CuesConfig(Optional.of(file), dir, dir, Optional.empty()),
                new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(CuesRun.ERRORS_EXIT, exit, log);
        assertTrue(log.contains("Cues the game plays that the map lacks (1): pass"), log);
        assertTrue(log.contains("Cues in the map the game never plays (1): pass.loud"), log);
        assertTrue(log.contains("Voice lines: no grabber index"), log);
    }
}
