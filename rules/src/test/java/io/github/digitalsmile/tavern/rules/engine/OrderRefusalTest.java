package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import org.junit.jupiter.api.Test;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderRefusalTest {

    @Test
    void eachRefusalSaysWhyAsTheEngineAlwaysDid() {
        var state = Given.state().melee(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCooldown(0, 2);
        assertEquals("no card instance 9", OrderRefusal.NO_INSTANCE.message(state, 0, 9));
        assertEquals("card 1 is not on the board of player 0", OrderRefusal.NOT_ON_BOARD.message(state, 0, 1));
        assertEquals("card 0 has no order", OrderRefusal.NO_ORDER.message(state, 0, 0));
        assertEquals("card 0 is locked", OrderRefusal.LOCKED.message(state, 0, 0));
        assertEquals("card 0 has no charges left", OrderRefusal.NO_CHARGES.message(state, 0, 0));
        assertEquals("card 0 is on cooldown for 2 more turn(s)", OrderRefusal.COOLDOWN.message(state, 0, 0));
        assertEquals("card 0 was placed this turn and has no Zeal", OrderRefusal.PLACED_THIS_TURN.message(state, 0, 0));
        assertEquals("the order of card 0 is not available on its row", OrderRefusal.UNAVAILABLE.message(state, 0, 0));
        assertThrows(IllegalStateException.class, () -> OrderRefusal.NONE.message(state, 0, 0));
    }
}
