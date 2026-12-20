package io.github.digitalsmile.tavern.sim.batch;

import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContenderTest {

    @Test
    void tiersAndViewParse() {
        assertEquals(Contender.RANDOM, Contender.parse("0"));
        assertEquals(Contender.LOOKAHEAD, Contender.parse(" Lookahead "));
        assertEquals(Contender.VIEW, Contender.parse("VIEW"));
        assertEquals(Contender.SEARCH, Contender.parse("search"));
        assertThrows(IllegalArgumentException.class, () -> Contender.parse("mcts"));
    }

    @Test
    void aTierSitsAsACharacterAndViewAsAPlayer() {
        var engine = new Engine();
        assertInstanceOf(CharacterOccupant.class, Contender.RANDOM.occupant(engine, 1));
        assertInstanceOf(CharacterOccupant.class, Contender.LOOKAHEAD.occupant(engine, 1));
        assertInstanceOf(RandomPlayer.class, Contender.VIEW.occupant(engine, 1));
        assertInstanceOf(CharacterOccupant.class, Contender.SEARCH.occupant(engine, 1));
        assertEquals(Contender.LOOKAHEAD, Contender.of(Tier.LOOKAHEAD));
        assertEquals(Contender.SEARCH, Contender.of(Tier.SEARCH));
    }

    @Test
    void labelsNameTheTier() {
        assertEquals("tier 0 (random)", Contender.RANDOM.label());
        assertEquals("tier 1 (lookahead)", Contender.LOOKAHEAD.label());
        assertEquals("tier 0 (from views)", Contender.VIEW.label());
        assertEquals("tier 2 (search)", Contender.SEARCH.label());
    }
}
