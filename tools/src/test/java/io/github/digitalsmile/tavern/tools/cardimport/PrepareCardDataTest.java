package io.github.digitalsmile.tavern.tools.cardimport;

import io.github.digitalsmile.tavern.cards.dump.DumpReader;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PrepareCardDataTest {

    @Test
    void joinsByCardIdEvenWhenTheLocalesArriveInDifferentOrders() throws IOException {
        var en = response("en", 7, 3);
        var ru = response("ru", 3, 7);
        var dump = DumpReader.parse(PrepareCardData.merge(Map.of("en", en, "ru", ru)));

        assertEquals("14.4.0", dump.gameVersion());
        assertEquals(2, dump.cards().size());
        var card = dump.card(7).orElseThrow();
        assertEquals(5, card.attributes().power());
        assertEquals("en7", card.text("en").orElseThrow().name());
        assertEquals("ru7", card.text("ru").orElseThrow().name());
    }

    @Test
    void rejectsIncompleteDuplicateAndMislabeledResponses() {
        var en = response("en", 3, 7);
        for (var ru : List.of(response("ru", 3, 5), response("ru", 3, 3), en)) {
            assertThrows(IOException.class, () -> PrepareCardData.merge(Map.of("en", en, "ru", ru)));
        }
    }

    @Test
    void staysOfflineAndPreservesAnInvalidLocalFile(@TempDir Path dir) throws IOException {
        var target = dir.resolve("data.json");
        assertThrows(IOException.class, () -> PrepareCardData.prepare(target, true));
        assertFalse(Files.exists(target));
        var original = "{\"request\":{\"REQUEST\":{\"version\":\"old\"}},\"response\":{}}";
        Files.writeString(target, original);
        assertThrows(IOException.class, () -> PrepareCardData.prepare(target, true));
        assertEquals(original, Files.readString(target));
    }

    private static JsonObject response(String language, int first, int second) {
        return JsonReader.parse("""
                {"request":{"status":200,"REQUEST":{"version":"14.4.0","language":"%1$s"}},
                 "response":{
                   "0":{"id":{"card":%2$d,"art":10},"attributes":{"power":5},"name":"%1$s%2$d"},
                   "1":{"id":{"card":%3$d,"art":10},"attributes":{"power":5},"name":"%1$s%3$d"}
                 }}
                """.formatted(language, first, second)).asObject();
    }
}
