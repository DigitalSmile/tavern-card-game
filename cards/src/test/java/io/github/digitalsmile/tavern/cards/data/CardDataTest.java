package io.github.digitalsmile.tavern.cards.data;

import io.github.digitalsmile.tavern.cards.fixture.FixtureDump;
import io.github.digitalsmile.tavern.cards.script.AbilityScripts;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class CardDataTest {

    @Test
    void loadsThePoolAndTheRequestedLocales() throws Exception {
        var data = CardData.load(FixtureDump.path(), AbilityScripts.of(Set.of(1001)), List.of("en", "ru"));

        assertEquals("14.4.0", data.pool().dumpVersion());
        assertEquals(4, data.pool().size());
        assertTrue(data.pool().require(1001).implemented());
        assertEquals(Set.of("en", "ru"), data.strings().keySet());
        assertEquals("RU Card 1002", data.strings("ru").find(1002).orElseThrow().name());
        assertEquals(0, data.strings("de").size(), "not loaded");
    }

    @Test
    void namesAreEnglishWithTheIdAsFallback() {
        var data = CardData.from(FixtureDump.read(), AbilityScripts.NONE, List.of("ru"));

        assertEquals("#1001", data.name(1001), "no English table loaded");
        assertEquals("EN Card 1001", CardData.from(FixtureDump.read(), AbilityScripts.NONE, CardData.LOCALES).name(1001));
        assertEquals("#1004", CardData.from(FixtureDump.read(), AbilityScripts.NONE, CardData.LOCALES).name(1004));
    }

    @Test
    void theStandardDataIsTheRealDumpWithTheStandardScripts() {
        var data = CardData.standard();

        assertSame(data, CardData.standard(), "loaded once");
        assertTrue(data.pool().size() > 1000, "the full pool, not a fixture");
        assertEquals("Swallow", data.name(NeutralBaseSetCards.SWALLOW));
        assertEquals(ScriptRegistry.standard().cards().size(),
                data.pool().entries().filter(e -> e.def().implemented()).count());
    }
}
