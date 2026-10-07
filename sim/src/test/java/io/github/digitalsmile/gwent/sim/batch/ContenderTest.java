package io.github.digitalsmile.gwent.sim.batch;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.RandomPlayer;
import io.github.digitalsmile.gwent.rules.engine.Engine;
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
        assertThrows(IllegalArgumentException.class, () -> Contender.parse("mcts"));
    }

    @Test
    void aTierSitsAsACharacterAndViewAsAPlayer() {
        var engine = new Engine();
        assertInstanceOf(CharacterOccupant.class, Contender.RANDOM.occupant(engine, 1));
        assertInstanceOf(CharacterOccupant.class, Contender.LOOKAHEAD.occupant(engine, 1));
        assertInstanceOf(RandomPlayer.class, Contender.VIEW.occupant(engine, 1));
        assertEquals(Contender.LOOKAHEAD, Contender.of(Tier.LOOKAHEAD));
    }

    @Test
    void labelsNameTheTier() {
        assertEquals("tier 0 (random)", Contender.RANDOM.label());
        assertEquals("tier 1 (lookahead)", Contender.LOOKAHEAD.label());
        assertEquals("tier 0 (from views)", Contender.VIEW.label());
    }
}
