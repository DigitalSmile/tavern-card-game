package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class ProbeTest {

    private final CardData data = CardData.standard();
    private final Engine engine = new Engine(ScriptRegistry.standard(), data.pool());

    @Test
    void aBudgetAgainstItselfIsEvenOnMirrorsAndAScoreIsAnElo() {
        var decks = DeckPool.standard().all().subList(0, 2);
        var probe = new Probe(engine, data.pool(), decks);
        var budget = BudgetSpec.parse("i20");
        var result = probe.run(budget, budget, 2, 3);
        // then: two games on each deck, from both seats
        assertEquals(4, result.games() + result.failures());
        assertEquals(0, result.failures());
        assertEquals(result, probe.run(budget, budget, 2, 3), "a function of its arguments");
        assertTrue(result.points() >= 0 && result.points() <= 4);
        assertEquals(0, new Probe.Result(5, 10, 0).elo(), 1e-9);
        assertTrue(new Probe.Result(8, 10, 0).elo() > 150);
        assertTrue(new Probe.Result(50, 100, 0).error() < new Probe.Result(5, 10, 0).error());
    }

    @Test
    void aProbeNeedsADeck() {
        assertThrows(IllegalArgumentException.class, () -> new Probe(engine, data.pool(), List.of()));
    }
}
