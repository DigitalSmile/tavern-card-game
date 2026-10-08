package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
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
        assertEquals(Opponent.of(Tier.LOOKAHEAD), config.opponent());
        assertFalse(config.autoplay());
        assertEquals(config.agentSeed(), MatchConfig.tier1(42).agentSeed(), "the same seed, the same opponent");
        assertEquals(Opponent.of(Tier.RANDOM), config.withTier(Tier.RANDOM).opponent());
        assertTrue(config.withAutoplay(true).autoplay());
    }

    @Test
    void aCharacterIsAnOpponent() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var config = MatchConfig.tier1(42).withOpponent(Opponent.of(zyvik));
        assertEquals(new Opponent.OfCharacter(zyvik, Dossier.EMPTY), config.opponent());
        assertEquals("zyvik (T2)", config.opponent().describe());
        assertEquals("tier 1", Opponent.of(Tier.LOOKAHEAD).describe());
        assertEquals(Tier.RANDOM, Opponent.of(Tier.RANDOM).agents());
    }
}
