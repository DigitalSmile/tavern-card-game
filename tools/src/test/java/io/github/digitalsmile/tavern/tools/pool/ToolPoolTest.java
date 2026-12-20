package io.github.digitalsmile.tavern.tools.pool;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.data.DataFile;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.tools.common.Args;
import io.github.digitalsmile.tavern.tools.common.UsageException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The pools on the real dump (ADR 0017: the card tests need `data.json`).
@Tag("data")
class ToolPoolTest {

    @Test
    void thePoolsAreChosenByTheirWords() {
        assertEquals(List.of("starter", "scripted"), Arrays.stream(ToolPool.values()).map(ToolPool::word).toList());
        for (var pool : ToolPool.values()) {
            var args = Args.parse(List.of("--pool", pool.word()), Set.of("pool"), Set.of());
            assertEquals(pool, args.choice("pool", ToolPool.class, ToolPool.STARTER));
        }
        var elves = Args.parse(List.of("--pool", "elves"), Set.of("pool"), Set.of());
        var error = assertThrows(UsageException.class, () -> elves.choice("pool", ToolPool.class, ToolPool.STARTER));
        assertEquals("--pool takes one of starter, scripted, got 'elves'", error.getMessage());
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
