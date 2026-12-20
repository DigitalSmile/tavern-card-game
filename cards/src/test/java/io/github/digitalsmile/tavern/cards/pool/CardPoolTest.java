package io.github.digitalsmile.tavern.cards.pool;

import io.github.digitalsmile.tavern.cards.dump.Dump;
import io.github.digitalsmile.tavern.cards.dump.DumpReader;
import io.github.digitalsmile.tavern.cards.fixture.FixtureDump;
import io.github.digitalsmile.tavern.cards.script.AbilityScripts;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardPoolTest {

    private static final Dump DUMP = FixtureDump.read();

    @Test
    void mapsTheDumpAndDropsSyndicateAndCoinCards() {
        var pool = CardPool.from(DUMP, AbilityScripts.NONE, Set.of(1001));

        assertEquals("14.4.0", pool.dumpVersion());
        assertEquals(List.of(1001, 1002, 1003, 1005), pool.entries().map(e -> e.def().id()).toList());
        assertEquals(Map.of(1004, "faction Syndicate", 1006, "refers to coins"), pool.excluded());

        var gold = pool.require(1001);
        assertEquals(Faction.NILFGAARD, gold.faction());
        assertEquals(CardType.UNIT, gold.type());
        assertEquals(CardColor.GOLD, gold.color());
        assertEquals(Rarity.LEGENDARY, gold.rarity());
        assertEquals(6, gold.power());
        assertEquals(9, gold.provision());
        assertEquals(List.of("Soldier", "Officer"), gold.categories());
        assertEquals(Set.of("deploy"), gold.keywords());
        assertEquals(501, gold.artId());
        assertTrue(gold.premium());
        var entry = pool.entry(1001).orElseThrow();
        assertEquals(List.of(1003), entry.related());
        assertEquals(701, entry.audioId());
        assertEquals("BaseSet", entry.set());

        assertEquals(Set.of("deploy", "order"), pool.require(1002).keywords(), "keyword case is normalized");
        assertFalse(pool.require(1002).premium());
        assertTrue(pool.entry(1003).orElseThrow().token());
        assertFalse(pool.entry(1003).orElseThrow().hasAbility());
        assertEquals(CardType.LEADER_ABILITY, pool.require(1005).type());
        assertEquals(Faction.MONSTERS, pool.require(1005).faction());
        assertTrue(pool.find(1004).isEmpty());
    }

    @Test
    void coverageGateImplementsScriptedCardsAndPlainBodiesOnly() {
        var pool = CardPool.from(DUMP, AbilityScripts.of(Set.of(1001)));

        assertTrue(pool.require(1001).implemented(), "scripted");
        assertFalse(pool.require(1002).implemented(), "unscripted ability");
        assertTrue(pool.require(1003).implemented(), "unit without ability text");
        assertFalse(pool.require(1005).implemented(), "unscripted leader");
        assertEquals(List.of(1001), pool.collectible().map(e -> e.def().id()).toList(),
                "the implemented token 1003 is never collectible");
        assertEquals(List.of(1001), pool.creatable().stream().map(CardDef::id).toList());
    }

    @Test
    void servesAsTheRulesCatalogForReplays() {
        CardCatalog catalog = CardPool.from(DUMP, AbilityScripts.NONE);

        assertEquals(1002, catalog.require(1002).id());
        assertThrows(IllegalArgumentException.class, () -> catalog.require(42));
    }

    @Test
    void rejectsDuplicateIds() {
        var twice = new Dump("14.4.0", List.of(DUMP.cards().getFirst(), DUMP.cards().getFirst()));

        assertThrows(IllegalArgumentException.class, () -> CardPool.from(twice, AbilityScripts.NONE));
    }

    @Test
    void ofOrdersSyntheticEntriesById() {
        var pool = CardPool.from(DUMP, AbilityScripts.NONE);
        var entries = pool.entries().toList().reversed();

        assertEquals(List.of(1001, 1002, 1003, 1005), CardPool.of(entries).entries().map(e -> e.def().id()).toList());
        assertEquals("", CardPool.of(entries).dumpVersion());
    }

    @Test
    void readsTheFixtureFile() throws Exception {
        assertEquals(DUMP.cards().size(), DumpReader.read(FixtureDump.path()).cards().size());
    }
}
