package io.github.digitalsmile.tavern.audio.cue;

import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CueMapTest {

    @Test
    void theBundledMapLoads() {
        var map = CueMap.bundled();
        assertEquals(List.of("en", "ru"), map.voiceLocales());
        var gold = map.slot("card.land.gold").orElseThrow();
        assertEquals(Bus.SFX, gold.bus());
        assertEquals(3, gold.variants());
        assertTrue(map.slot("music.menu").orElseThrow().loop());
        assertEquals(Optional.empty(), map.slot("voice.X.en"));
    }

    @Test
    void readsWhatItWrites(@TempDir Path dir) throws IOException {
        var map = new CueMap(List.of(
                new CueSlot("card.hover", Bus.UI, 4, false, List.of("ui/hover-1.ogg", "ui/hover-2.ogg")),
                new CueSlot("amb.skellige", Bus.AMBIENCE, 0, true, List.of())), List.of("en"));
        var file = dir.resolve("cue-map.json");
        Files.writeString(file, JsonWriter.pretty(map.json()));
        assertEquals(map, CueMap.read(file));
    }

    @Test
    void rejectsDuplicatesVoiceEntriesAndOtherSchemas() {
        var slot = new CueSlot("pass", Bus.SFX, 1, false, List.of());
        assertThrows(IllegalArgumentException.class, () -> new CueMap(List.of(slot, slot), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new CueMap(List.of(new CueSlot("voice.LINE.en", Bus.VOICE, 0, false, List.of())), List.of()));
        var other = JsonReader.parse("{\"schema\": 2, \"cues\": {}}").asObject();
        assertThrows(IllegalArgumentException.class, () -> CueMap.parse(other));
    }

    @Test
    void optionalFieldsDefault() {
        var map = CueMap.parse(JsonReader.parse("{\"schema\": 1, \"cues\": {\"pass\": {\"bus\": \"sfx\"}}}").asObject());
        var pass = map.slot("pass").orElseThrow();
        assertEquals(0, pass.variants());
        assertEquals(List.of(), pass.files());
        assertEquals(List.of(), map.voiceLocales());
    }
}
