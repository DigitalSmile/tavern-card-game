package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.cards.fixture.FixtureDump;
import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.script.AbilityScripts;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardImportTest {

    @TempDir
    Path out;

    @Test
    void histogramCountsCardsPerKeywordMostFrequentFirst() {
        var pool = CardPool.from(FixtureDump.read(), AbilityScripts.NONE);

        var histogram = CardImport.histogram(pool.entries().toList());

        assertEquals(List.of("deploy", "order"), List.copyOf(histogram.get("total").keySet()));
        assertEquals(2, histogram.get("total").get("deploy"));
        assertEquals(2, histogram.get("total").get("order"));
        assertEquals(Map.of("deploy", 1), histogram.get("NILFGAARD"));
    }

    @Test
    void cardsJsonListsEveryPoolField() {
        var entry = CardPool.from(FixtureDump.read(), AbilityScripts.of(Set.of(1001)), Set.of(1001))
                .entry(1001).orElseThrow();

        var json = CardImport.json(entry);

        assertEquals(1001, json.integer("id"));
        assertEquals("NILFGAARD", json.string("faction"));
        assertEquals("LEGENDARY", json.string("rarity"));
        assertEquals(9, json.integer("provision"));
        assertTrue(json.bool("premium", false));
        assertTrue(json.bool("implemented", false));
        assertEquals("BaseSet", json.string("set"));
        assertEquals(List.of(1003), json.array("related").map(JsonValue::asInt));
    }

    @Test
    void runWritesCardsStringsAndKeywordsAndReadsPremiumFromGrabberIndex(@TempDir Path grabbed) throws Exception {
        JsonWriter.writeFile(grabbed.resolve("index.json"), JsonReader.parse("""
                {"cards": {"1002": {"premium": {"available": true, "files": {}}}, "1001": {"artId": 501}}}
                """));
        var log = new ByteArrayOutputStream();
        var config = new CardImportConfig(fixture(), out, Optional.of(grabbed), List.of("en", "ru"));

        var exit = new CardImport(config, new PrintStream(log, true, StandardCharsets.UTF_8)).run();

        assertEquals(0, exit);
        var cards = JsonReader.read(out.resolve("cards.json")).asObject();
        assertEquals("14.4.0", cards.string("dumpVersion"));
        var byId = cards.array("cards").map(v -> v.asObject());
        assertEquals(4, byId.size());
        JsonObject second = byId.get(1);
        assertEquals(1002, second.integer("id"));
        assertTrue(second.bool("premium", false));
        assertEquals("NORTHERN_REALMS", second.string("faction"));
        assertEquals("faction Syndicate", cards.object("excluded").string("1004"));

        var ru = JsonReader.read(out.resolve("strings/ru.json")).asObject();
        assertEquals("RU Card 1001", ru.object("1001").string("name"));
        assertFalse(ru.has("1004"), "excluded cards get no strings");
        var keywords = JsonReader.read(out.resolve("keywords.json")).asObject();
        assertEquals(2, keywords.object("total").integer("deploy"));
        var report = log.toString(StandardCharsets.UTF_8);
        assertTrue(report.contains("Imported 4 cards"), report);
        assertTrue(report.contains("Coverage (implemented / collectible pool)"), report);
    }

    @Test
    void configDefaults() {
        var config = CardImportConfig.fromArgs(List.of("--data", "d.json"));

        assertEquals(Path.of("dump", "card-data"), config.out());
        assertEquals(List.of("en", "ru"), config.locales());
        assertTrue(config.grabbed().isEmpty());
    }

    private static Path fixture() {
        return FixtureDump.path();
    }
}
