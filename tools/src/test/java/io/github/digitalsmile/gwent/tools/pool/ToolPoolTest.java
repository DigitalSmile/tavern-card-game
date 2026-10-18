package io.github.digitalsmile.gwent.tools.pool;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.data.DataFile;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.tools.cli.UsageException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The pools on the real dump (ADR 0017: the card tests need `data.json`).
@Tag("data")
class ToolPoolTest {

    @Test
    void thePoolsParseByTheirWords() {
        assertEquals(Set.of("starter", "scripted"), ToolPool.NAMES);
        for (var pool : ToolPool.values()) {
            assertEquals(pool, ToolPool.parse(pool.word()));
        }
        assertEquals(ToolPool.SCRIPTED, ToolPool.parse(" Scripted "));
        assertThrows(UsageException.class, () -> ToolPool.parse("elves"));
    }

    @Test
    void theStartersComeInTheirDecksOrderAndTheScriptedAreTheRegistrys() throws IOException {
        var registry = ScriptRegistry.standard();
        var data = CardData.load(DataFile.locate(), registry, List.of("en"));

        var starter = ToolPool.STARTER.cards(data, registry);
        var first = StarterDecks.all().getFirst().list();
        assertEquals(List.of(first.leaderId(), first.stratagemId(), first.cardIds().getFirst()),
                starter.stream().limit(3).map(CardDef::id).toList());
        assertEquals(100, starter.size());

        var scripted = ToolPool.SCRIPTED.cards(data, registry).stream().map(CardDef::id).toList();
        var registered = registry.cards().stream().map(ScriptedCard::id)
                .filter(id -> data.pool().find(id).isPresent()).toList();
        assertEquals(registered, scripted);
        assertTrue(scripted.containsAll(starter.stream().map(CardDef::id).toList()), "every starter card is scripted");
    }
}
