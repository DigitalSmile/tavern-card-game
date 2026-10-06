package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchConfigTest {

    @Test
    void tierOneDerivesTheAgentSeed() {
        var config = MatchConfig.tier1(42);
        assertEquals(42, config.matchSeed());
        assertNotEquals(42, config.agentSeed());
        assertEquals(Tier.LOOKAHEAD, config.tier());
        assertFalse(config.autoplay());
        assertEquals(config.agentSeed(), MatchConfig.tier1(42).agentSeed(), "the same seed, the same opponent");
        assertEquals(Tier.RANDOM, config.withTier(Tier.RANDOM).tier());
        assertTrue(config.withAutoplay(true).autoplay());
    }
}
