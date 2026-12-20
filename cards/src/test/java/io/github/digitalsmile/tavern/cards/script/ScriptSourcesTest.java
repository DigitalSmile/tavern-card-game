package io.github.digitalsmile.tavern.cards.script;

import io.github.digitalsmile.tavern.cards.script.monsters.MonstersCursedToadCards;
import io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScriptSourcesTest {

    /// The registry's card ids in registration order, as `List.hashCode()`.
    private static final int ORDER_HASH = 1588484817;

    @Test
    void everyClassIsListedOnce() {
        var types = ScriptSources.ALL.stream().map(ScriptSources.Source::type).toList();
        assertEquals(types.size(), new HashSet<>(types).size());
        assertEquals(NeutralStarterCards.class, types.getFirst());
        assertEquals(MonstersCursedToadCards.class, types.getLast());
    }

    @Test
    void theStandardRegistryHoldsTheSourcesScriptsInTheirOrder() {
        var expected = ScriptSources.ALL.stream().flatMap(source -> source.all().get().stream())
                .map(ScriptedCard::id).toList();
        assertEquals(expected, ScriptRegistry.standard().cards().stream().map(ScriptedCard::id).toList());
    }

    /// Create offers and random pools come from the card pool, in card id order, so the registration order
    /// shows only in the order of reports (`premium-coverage`); a change to it is still made on purpose.
    @Test
    void theRegistrationOrderIsPinned() {
        var ids = ScriptRegistry.standard().cards().stream().map(ScriptedCard::id).toList();
        assertEquals(1191, ids.size());
        assertEquals(ORDER_HASH, ids.hashCode());
    }
}
