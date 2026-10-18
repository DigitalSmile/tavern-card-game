package io.github.digitalsmile.gwent.audio.cue;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/// The hand-edited cue map (design system 8.2, ADR 0041): every cue id the design names, its bus,
/// the number of variants the design asks for, and the audio pack files that sound it. Voice lines
/// are not listed; `voiceLocales` names the locales whose lines the grab supplies.
///
/// The map ships in this module's resources ([#bundled()]). Nothing plays it: the game has no sound.
/// `gwent-tools cues` checks it against the rules' catalogue and an audio pack.
public record CueMap(List<CueSlot> slots, List<String> voiceLocales) {

    public static final int SCHEMA = 1;
    /// Resource name of the bundled map.
    public static final String RESOURCE = "cue-map.json";

    public CueMap {
        slots = List.copyOf(slots);
        voiceLocales = List.copyOf(voiceLocales);
        var ids = new HashSet<String>();
        for (var slot : slots) {
            if (!ids.add(slot.id())) {
                throw new IllegalArgumentException("cue " + slot.id() + " is listed twice");
            }
            if (slot.id().startsWith(VoiceCues.PREFIX)) {
                throw new IllegalArgumentException("voice cues come from the card → lines table, not the map: " + slot.id());
            }
        }
    }

    public Optional<CueSlot> slot(String id) {
        return slots.stream().filter(s -> s.id().equals(id)).findFirst();
    }

    /// The map the game ships with.
    public static CueMap bundled() {
        try (InputStream in = CueMap.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("no bundled " + RESOURCE);
            }
            return parse(JsonReader.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).asObject());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static CueMap read(Path file) throws IOException {
        return parse(JsonReader.read(file).asObject());
    }

    static CueMap parse(JsonObject root) {
        int schema = root.integer("schema");
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("cue map schema " + schema + ", expected " + SCHEMA);
        }
        var slots = new ArrayList<CueSlot>();
        root.object("cues").members().forEach((id, value) -> {
            var cue = value.asObject();
            slots.add(new CueSlot(id, Bus.of(cue.string("bus")), cue.find("variants").map(JsonValue::asInt).orElse(0),
                    cue.bool("loop", false), cue.find("files").map(f -> f.asArray().map(JsonValue::asText)).orElse(List.of())));
        });
        var locales = root.find("voice").map(JsonValue::asObject).map(v -> v.array("locales"))
                .map(a -> a.map(JsonValue::asText)).orElse(List.of());
        return new CueMap(slots, locales);
    }

    /// The map as JSON, in the shape [#read] takes.
    public JsonObject json() {
        var cues = JsonObject.builder();
        for (var slot : slots) {
            var cue = JsonObject.builder().put("bus", slot.bus().key());
            if (slot.variants() > 0) {
                cue.put("variants", slot.variants());
            }
            if (slot.loop()) {
                cue.put("loop", true);
            }
            cues.put(slot.id(), cue.put("files", JsonArray.ofStrings(slot.files())).build());
        }
        return JsonObject.builder()
                .put("schema", SCHEMA)
                .put("voice", JsonObject.builder().put("locales", JsonArray.ofStrings(voiceLocales)).build())
                .put("cues", cues.build())
                .build();
    }
}
