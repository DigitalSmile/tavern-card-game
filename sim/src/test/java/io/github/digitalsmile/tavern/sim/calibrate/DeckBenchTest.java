package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class DeckBenchTest {

    private final CardData data = CardData.standard();
    private final Engine engine = new Engine(ScriptRegistry.standard(), data.pool());

    @Test
    void aVariantMeetsEveryOtherDeckOnTheSameSeeds() {
        var pool = DeckPool.standard().all().subList(0, 3);
        var bench = new DeckBench(engine, data.pool(), pool);
        var first = pool.getFirst();
        var variants = List.of(new DeckBench.Variant("a", first), new DeckBench.Variant("b", first));
        var results = bench.run(variants, Map.of(), BudgetSpec.parse("i20"), 2, 5);
        // then: the deck it would replace is left out, the others met from both seats
        var a = results.getFirst();
        assertEquals(List.of(pool.get(1).id(), pool.get(2).id()), List.copyOf(a.byDeck().keySet()));
        assertEquals(4, a.games());
        assertFalse(a.cards().isEmpty(), "its cards are rated");
        // and: the same deck on the same seeds plays the same games
        assertEquals(a.points(), results.get(1).points());
        assertEquals(a.rating(), results.get(1).rating(), 1e-9);
    }

    @Test
    void thePerformanceIsTheRatingThatExpectsTheScore() {
        var even = Collections.nCopies(10, 1500.0);
        assertEquals(1500, DeckBench.performance(5, even), 0.5);
        assertTrue(DeckBench.performance(8, even) > 1600);
        assertTrue(DeckBench.performance(2, even) < 1400);
        assertTrue(DeckBench.performance(10, even) < 2200, "a win and a loss keep a clean sweep finite");
    }

    @Test
    void aBenchNeedsAPool() {
        assertThrows(IllegalArgumentException.class, () -> new DeckBench(engine, data.pool(), List.of()));
    }
}
