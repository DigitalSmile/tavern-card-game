package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.cards.script.monsters.MonstersCursedToadCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScriptSourcesTest {

    @Test
    void everyClassIsListedOnce() {
        var types = ScriptSources.ALL.stream().map(ScriptSources.Source::type).toList();
        assertEquals(types.size(), new HashSet<>(types).size());
        assertEquals(NeutralCards.class, types.getFirst());
        assertEquals(MonstersCursedToadCards.class, types.getLast());
    }

    @Test
    void theStandardRegistryHoldsTheSourcesScriptsInTheirOrder() {
        var expected = ScriptSources.ALL.stream().flatMap(source -> source.all().get().stream())
                .map(ScriptedCard::id).toList();
        assertEquals(expected, ScriptRegistry.standard().cards().stream().map(ScriptedCard::id).toList());
    }
}
