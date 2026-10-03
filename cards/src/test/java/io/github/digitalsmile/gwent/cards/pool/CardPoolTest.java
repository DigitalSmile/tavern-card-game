package io.github.digitalsmile.gwent.cards.pool;

import io.github.digitalsmile.gwent.cards.script.AbilityScripts;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardPoolTest {

    /// Same shape card-import writes (schema 1).
    static final String CARDS_JSON = """
            {"schema": 1, "dumpVersion": "14.4.0", "cards": [
              {"id": 1001, "faction": "NILFGAARD", "type": "UNIT", "color": "GOLD", "rarity": "LEGENDARY",
               "power": 6, "armor": 0, "provision": 9, "categories": ["Soldier", "Officer"], "keywords": ["deploy"],
               "artId": 501, "audioId": 701, "premium": true, "set": "BaseSet", "token": false, "hasAbility": true,
               "related": [1003]},
              {"id": 1002, "faction": "NORTHERN_REALMS", "type": "UNIT", "color": "BRONZE", "rarity": "COMMON",
               "power": 4, "armor": 2, "provision": 4, "categories": [], "keywords": [],
               "artId": 502, "audioId": 0, "premium": false, "set": "BaseSet", "token": false, "hasAbility": false,
               "related": []},
              {"id": 1003, "faction": "NEUTRAL", "type": "UNIT", "color": "BRONZE", "rarity": "COMMON",
               "power": 2, "armor": 0, "provision": 0, "categories": ["Token"], "keywords": [],
               "artId": 503, "audioId": 0, "premium": false, "set": "NonOwnable", "token": true, "hasAbility": false,
               "related": []},
              {"id": 1005, "faction": "MONSTERS", "type": "LEADER_ABILITY", "color": "LEADER", "rarity": "LEGENDARY",
               "power": 0, "armor": 0, "provision": 15, "categories": ["Leader"], "keywords": ["order"],
               "artId": 505, "audioId": 705, "premium": false, "set": "BaseSet", "token": false, "hasAbility": true,
               "related": []}
            ], "excluded": {"1004": "faction Syndicate"}}
            """;

    @Test
    void loadsDefinitionsAndMetadata(@TempDir Path dir) throws Exception {
        var file = dir.resolve("cards.json");
        Files.writeString(file, CARDS_JSON);

        var pool = CardPool.load(file, AbilityScripts.NONE);

        assertEquals("14.4.0", pool.dumpVersion());
        assertEquals(4, pool.size());
        var gold = pool.require(1001);
        assertEquals(Faction.NILFGAARD, gold.faction());
        assertEquals(CardColor.GOLD, gold.color());
        assertEquals(List.of("Soldier", "Officer"), gold.categories());
        assertEquals(Set.of("deploy"), gold.keywords());
        assertTrue(gold.premium());
        assertEquals(2, pool.require(1002).armor());
        assertEquals(CardType.LEADER_ABILITY, pool.require(1005).type());
        var entry = pool.entry(1001).orElseThrow();
        assertEquals(List.of(1003), entry.related());
        assertEquals(701, entry.audioId());
        assertTrue(pool.find(9999).isEmpty());
    }

    @Test
    void coverageGateImplementsScriptedCardsAndPlainBodiesOnly() {
        var pool = parse(AbilityScripts.of(Set.of(1001)));

        assertTrue(pool.require(1001).implemented(), "scripted");
        assertTrue(pool.require(1002).implemented(), "unit without ability text");
        assertFalse(pool.require(1005).implemented(), "unscripted ability");
        assertEquals(List.of(1001, 1002), pool.collectible().map(e -> e.def().id()).toList(),
                "the implemented token 1003 is never collectible");
    }

    @Test
    void servesAsTheRulesCatalogForReplays() {
        CardCatalog catalog = parse(AbilityScripts.NONE);

        assertEquals(1002, catalog.require(1002).id());
        assertThrows(IllegalArgumentException.class, () -> catalog.require(42));
    }

    @Test
    void rejectsUnknownSchemaAndDuplicates() {
        var wrongSchema = JsonReader.parse(CARDS_JSON.replace("\"schema\": 1", "\"schema\": 2")).asObject();
        var duplicate = JsonReader.parse(CARDS_JSON.replace("\"id\": 1002", "\"id\": 1001")).asObject();

        assertThrows(IllegalArgumentException.class, () -> CardPool.parse(wrongSchema, AbilityScripts.NONE));
        assertThrows(IllegalArgumentException.class, () -> CardPool.parse(duplicate, AbilityScripts.NONE));
    }

    static CardPool parse(AbilityScripts scripts) {
        return CardPool.parse(JsonReader.parse(CARDS_JSON).asObject(), scripts);
    }
}
