package io.github.digitalsmile.tavern.app.match.hold;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassHoldTest {

    private final PassHold hold = new PassHold();

    @Test
    void aHoldFillsOverASecondAndIsThenDue() {
        assertFalse(hold.holding());
        assertEquals(0, hold.progress(5));
        hold.press(10);
        assertTrue(hold.holding());
        assertEquals(0.5, hold.progress(10.5), 1e-9);
        assertFalse(hold.due(10.9));
        assertTrue(hold.due(11.0));
        assertEquals(1, hold.progress(12), "it stops at full");
    }

    @Test
    void aRepeatKeepsTheStartAndAReleaseEndsIt() {
        hold.press(10);
        hold.press(10.6);
        assertEquals(0.6, hold.progress(10.6), 1e-9, "the key's auto-repeat does not restart it");
        hold.release();
        assertFalse(hold.holding());
        assertFalse(hold.due(20));
        hold.press(30);
        assertEquals(0, hold.progress(30), "a new hold starts over");
    }
}
