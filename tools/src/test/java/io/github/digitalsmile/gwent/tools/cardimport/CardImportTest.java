package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.tools.dump.DumpReader;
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
    void convertDropsSyndicateAndCoinCardsAndMapsTheRest() throws Exception {
        var result = CardImport.convert(DumpReader.read(fixture()), Map.of(1001, true));

        assertEquals(List.of(1001, 1002, 1003, 1005), result.cards().stream().map(c -> c.def().id()).toList());
        assertEquals(Map.of(1004, "faction Syndicate", 1006, "refers to coins"), result.excluded());

        var gold = result.cards().getFirst();
        assertEquals(Faction.NILFGAARD, gold.def().faction());
        assertEquals(CardType.UNIT, gold.def().type());
        assertEquals(CardColor.GOLD, gold.def().color());
        assertEquals(Rarity.LEGENDARY, gold.def().rarity());
        assertEquals(6, gold.def().power());
        assertEquals(9, gold.def().provision());
        assertEquals(List.of("Soldier", "Officer"), gold.def().categories());
        assertEquals(Set.of("deploy"), gold.def().keywords());
        assertTrue(gold.def().premium());
        assertFalse(gold.def().implemented());
        assertEquals(List.of(1003), gold.related());

        var bronze = result.cards().get(1);
        assertEquals(Set.of("deploy", "order"), bronze.def().keywords(), "keyword case is normalized");
        assertFalse(bronze.def().premium());

        var token = result.cards().get(2);
        assertTrue(token.token());
        assertFalse(token.hasAbility());

        var leader = result.cards().get(3);
        assertEquals(CardType.LEADER_ABILITY, leader.def().type());
        assertEquals(Faction.MONSTERS, leader.def().faction());
    }

    @Test
    void histogramCountsCardsPerKeywordMostFrequentFirst() throws Exception {
        var result = CardImport.convert(DumpReader.read(fixture()), Map.of());

        var histogram = CardImport.histogram(result.cards());

        assertEquals(List.of("deploy", "order"), List.copyOf(histogram.get("total").keySet()));
        assertEquals(2, histogram.get("total").get("deploy"));
        assertEquals(2, histogram.get("total").get("order"));
        assertEquals(Map.of("deploy", 1), histogram.get("NILFGAARD"));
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
        assertTrue(log.toString(StandardCharsets.UTF_8).contains("Imported 4 cards"));
    }

    @Test
    void configDefaults() {
        var config = CardImportConfig.fromArgs(List.of("--data", "d.json"));

        assertEquals(Path.of("dump", "card-data"), config.out());
        assertEquals(List.of("en", "ru"), config.locales());
        assertTrue(config.grabbed().isEmpty());
    }

    private static Path fixture() throws Exception {
        return Path.of(CardImportTest.class.getResource("/fixtures/data.json").toURI());
    }
}
