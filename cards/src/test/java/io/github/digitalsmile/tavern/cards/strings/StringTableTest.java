package io.github.digitalsmile.tavern.cards.strings;

import io.github.digitalsmile.tavern.cards.fixture.FixtureDump;
import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.script.AbilityScripts;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StringTableTest {

    @Test
    void readsOneLocaleOfThePoolCardsFromTheDump() {
        var dump = FixtureDump.read();
        var pool = CardPool.from(dump, AbilityScripts.NONE);

        var russian = StringTable.from(dump, "ru", pool);

        assertEquals("ru", russian.locale());
        assertEquals(4, russian.size(), "excluded cards get no strings");
        var gold = russian.find(1001).orElseThrow();
        assertEquals("RU Card 1001", gold.name());
        assertEquals("Soldier, Officer", gold.category());
        assertEquals("RU flavor 1001", gold.flavor());
        assertTrue(gold.abilityHtml().contains("keyword deploy"));
        assertTrue(russian.find(1004).isEmpty(), "Syndicate");
        assertEquals(0, StringTable.from(dump, "jp", pool).size());
    }

    @Test
    void fallsBackPerCard() {
        var english = StringTable.of("en", Map.of(
                1001, new CardStrings("Card", "", "", "", "", ""),
                1002, new CardStrings("Other", "", "Deploy: x", "", "", "")));
        var russian = StringTable.of("ru", Map.of(1001, new CardStrings("Карта", "Солдат", "", "", "", "…")));

        assertEquals("Карта", russian.get(1001, english).name());
        assertEquals("Other", russian.get(1002, english).name());
        assertEquals("", english.get(1001, english).flavor());
        assertEquals(CardStrings.EMPTY, russian.get(7, english));
        assertTrue(russian.find(1002).isEmpty());
    }
}
