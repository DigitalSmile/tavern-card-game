package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.ai.agent.SearchAgent;
import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class MatchConfigTest {

    @Test
    void tierOneDerivesTheAgentSeed() {
        var config = MatchConfig.tier1(42);
        assertEquals(42, config.matchSeed());
        assertNotEquals(42, config.agentSeed());
        assertEquals(Opponent.of(Tier.LOOKAHEAD), config.opponent());
        assertFalse(config.autoplay());
        assertEquals(config.agentSeed(), MatchConfig.tier1(42).agentSeed(), "the same seed, the same opponent");
        assertEquals(Opponent.of(Tier.RANDOM), config.withOpponent(Opponent.of(Tier.RANDOM)).opponent());
        assertTrue(config.withAutoplay(true).autoplay());
    }

    @Test
    void aCharacterIsAnOpponent() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var config = MatchConfig.tier1(42).withOpponent(Opponent.of(zyvik));
        assertEquals(new Opponent.OfCharacter(zyvik, Dossier.EMPTY, 1), config.opponent());
        assertEquals("zyvik (T2)", config.opponent().describe());
        assertEquals("tier 1", Opponent.of(Tier.LOOKAHEAD).describe());
        assertEquals(Tier.RANDOM, Opponent.of(Tier.RANDOM).agents());
    }

    @Test
    void aCharacterThinksAsHardAsItIsAsked() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        assertEquals(new Opponent.OfCharacter(zyvik, Dossier.EMPTY, 0.1), Opponent.of(zyvik).thinking(0.5).thinking(0.2));
        assertEquals(Opponent.of(Tier.SEARCH), Opponent.of(Tier.SEARCH).thinking(0.1), "a tier thinks as it does");
        assertInstanceOf(SearchAgent.class, Opponent.of(zyvik).agents().create(new Engine(), 1));
        assertThrows(IllegalArgumentException.class, () -> Opponent.of(zyvik).thinking(0));
    }
}
