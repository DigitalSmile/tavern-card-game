package io.github.digitalsmile.tavern.tournament.run.store;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Run files the game wrote (ADR 0229): each of [RunSaves] reads to its Run, and the Run writes the file's
/// text again. The codec of schema 3 wrote a Collection's cards in the order of a hash map, which differs from
/// one process to the next; this codec writes them in card id order, and these tests compare the cards so.
@Tag("data")
class RunSavesTest {

    private static final RunCodec CODEC = new RunCodec(Roster.standard(), DeckPool.standard());

    private static String file(String name) {
        try (var in = RunSavesTest.class.getResourceAsStream("saves/" + name + ".json")) {
            if (in == null) {
                throw new IllegalArgumentException("no save " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// `text` with every Collection's cards in card id order, pretty as the Run file is.
    static String sorted(String text) {
        var root = JsonReader.parse(text).asObject();
        if (!(root.find("modern").orElse(null) instanceof JsonObject modern)) {
            return JsonWriter.pretty(root);
        }
        var entrants = modern.array("entrants").map(value -> {
            var entrant = new LinkedHashMap<>(value.asObject().members());
            for (var stock : List.of("bound", "unbound")) {
                var pairs = new ArrayList<>(((JsonArray) entrant.get(stock)).values());
                pairs.sort(Comparator.comparingInt(pair -> pair.asArray().get(0).asInt()));
                entrant.put(stock, new JsonArray(pairs));
            }
            return (JsonValue) new JsonObject(entrant);
        });
        var world = new LinkedHashMap<>(modern.members());
        world.put("entrants", new JsonArray(entrants));
        var members = new LinkedHashMap<>(root.members());
        members.put("modern", new JsonObject(world));
        return JsonWriter.pretty(new JsonObject(members));
    }

    @Test
    void everySaveOfTheCurrentSchemaReadsToItsRunAndWritesItsTextAgain() {
        assertEquals(14, RunSaves.CURRENT.size());
        RunSaves.CURRENT.forEach((name, run) -> {
            var text = file(name);
            assertTrue(text.contains("\"schema\": " + RunCodec.SCHEMA), name);
            var read = CODEC.read(JsonReader.parse(text));
            assertEquals(run.get(), read, name);
            var written = JsonWriter.pretty(CODEC.write(read));
            assertEquals(sorted(text), written, name);
            if (!text.contains("\"modern\"")) {
                assertEquals(text, written, name + ", without Collections, to the byte");
            }
        });
    }

    @Test
    void everySaveOfAnOlderSchemaReadsToItsRunAndWritesTheCurrentSchema() {
        RunSaves.OLDER.forEach((name, run) -> {
            var text = file(name);
            assertTrue(text.contains("\"schema\": " + name.charAt("schema-".length())), name);
            var read = CODEC.read(JsonReader.parse(text));
            assertEquals(run.get(), read, name);
            var current = file(name.substring("schema-1-".length()));
            assertEquals(sorted(current), JsonWriter.pretty(CODEC.write(read)), name);
        });
    }
}
