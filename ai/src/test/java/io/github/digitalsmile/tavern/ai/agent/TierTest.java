package io.github.digitalsmile.tavern.ai.agent;

import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TierTest {

    @Test
    void parsesNamesAndNumbers() {
        assertEquals(Tier.RANDOM, Tier.parse("random"));
        assertEquals(Tier.RANDOM, Tier.parse(" 0 "));
        assertEquals(Tier.LOOKAHEAD, Tier.parse("LookAhead"));
        assertEquals(Tier.LOOKAHEAD, Tier.parse("1"));
        assertEquals(Tier.SEARCH, Tier.parse("Search"));
        assertEquals(Tier.SEARCH, Tier.parse("2"));
        assertThrows(IllegalArgumentException.class, () -> Tier.parse("mcts"));
    }

    @Test
    void createsTheTiersAgent() {
        var engine = new Engine();
        assertInstanceOf(RandomAgent.class, Tier.RANDOM.create(engine, 1));
        assertInstanceOf(LookaheadAgent.class, Tier.LOOKAHEAD.create(engine, 1));
        assertInstanceOf(SearchAgent.class, Tier.SEARCH.create(engine, 1));
        assertEquals(1, Tier.LOOKAHEAD.number());
        assertEquals(2, Tier.SEARCH.number());
    }
}
