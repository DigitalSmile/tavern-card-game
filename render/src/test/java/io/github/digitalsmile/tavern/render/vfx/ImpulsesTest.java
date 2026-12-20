package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.vfx.Layer.Impulse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImpulsesTest {

    @Test
    void anImpulseRisesQuicklyThenDiesAway() {
        var impulses = new Impulses();
        impulses.add(new Impulse(ImpulseKind.VIGNETTE, 0.4f, 0.5, 1.0), 10, 1);
        assertSame(ScreenImpulse.NONE, impulses.at(10.2), "not before its start");
        assertEquals(0.2f, impulses.at(10.5 + Impulses.ATTACK / 2).vignette(), 1e-5, "half way up");
        assertEquals(0.4f, impulses.at(10.5 + Impulses.ATTACK).vignette(), 1e-5, "its peak");
        float later = impulses.at(11.2).vignette();
        assertTrue(later > 0 && later < 0.4f, "dying away: " + later);
        assertSame(ScreenImpulse.NONE, impulses.at(11.5), "gone at its end");
    }

    @Test
    void theSpeedScalesItsTimes() {
        var impulses = new Impulses();
        impulses.add(new Impulse(ImpulseKind.CHROMATIC, 0.01f, 0.4, 1.0), 0, 0.5);
        assertSame(ScreenImpulse.NONE, impulses.at(0.19));
        assertEquals(0.01f, impulses.at(0.2 + 0.5 * Impulses.ATTACK).chromatic(), 1e-6);
        assertSame(ScreenImpulse.NONE, impulses.at(0.7));
    }

    @Test
    void impulsesOfAKindAddUpAndTheVignetteStopsAtOne() {
        var impulses = new Impulses();
        var strong = new Impulse(ImpulseKind.VIGNETTE, 0.7f, 0, 1);
        impulses.add(strong, 0, 1);
        impulses.add(strong, 0, 1);
        impulses.add(new Impulse(ImpulseKind.CHROMATIC, 0.003f, 0, 1), 0, 1);
        impulses.add(new Impulse(ImpulseKind.CHROMATIC, 0.002f, 0, 1), 0, 1);
        var at = impulses.at(Impulses.ATTACK);
        assertEquals(1, at.vignette());
        assertEquals(0.005f, at.chromatic(), 1e-6);
        assertEquals(0, at.withoutChromatic().chromatic());
        impulses.clear();
        assertSame(ScreenImpulse.NONE, impulses.at(Impulses.ATTACK));
    }

    @Test
    void badImpulsesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Impulse(ImpulseKind.VIGNETTE, -1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Impulse(ImpulseKind.VIGNETTE, 1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ScreenImpulse(2, 0));
    }
}
