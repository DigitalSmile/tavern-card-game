package io.github.digitalsmile.tavern.render.post;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FocusFadeTest {

    @Test
    void theBoardIsInFocusUntilAPanelOpens() {
        var fade = new FocusFade();
        assertEquals(0, fade.amount(0));
        assertFalse(fade.on());
        assertFalse(fade.set(false, 1), "no change");
    }

    @Test
    void itBlursOverOpenAndComesBackOverClose() {
        var fade = new FocusFade();
        assertTrue(fade.set(true, 10));
        assertEquals(0, fade.amount(10), 1e-6);
        float half = fade.amount(10 + FocusFade.OPEN / 2);
        assertTrue(half > 0.5f && half < 1, "ease-arrive: past half way at half the time: " + half);
        assertEquals(1, fade.amount(10 + FocusFade.OPEN), 1e-6);
        assertEquals(1, fade.amount(100));
        assertTrue(fade.set(false, 20));
        assertEquals(1, fade.amount(20), 1e-6);
        assertEquals(0, fade.amount(20 + FocusFade.CLOSE), 1e-6);
    }

    @Test
    void aPanelClosedHalfWayTurnsBackFromWhereItWas() {
        var fade = new FocusFade();
        fade.set(true, 0);
        float reached = fade.amount(0.1);
        fade.set(false, 0.1);
        assertEquals(reached, fade.amount(0.1), 1e-6, "no jump");
        assertTrue(fade.amount(0.15) < reached);
        assertEquals(0, fade.amount(0.1 + FocusFade.CLOSE), 1e-6);
    }
}
