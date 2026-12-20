package io.github.digitalsmile.tavern.render.anim;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringTest {

    private static final Vec3 TARGET = new Vec3(1, 0, 0);
    /// The game's spring (`spring-ui`), whatever the motion tokens make it (ADR 0208).
    private static final MotionTokens GAME = MotionTokens.bundled();

    private static Spring game() {
        return new Spring(Vec3.ZERO, GAME.springStiffness(), GAME.springDamping());
    }

    @Test
    void anUnderdampedSpringSettlesWithinHalfASecondAndOvershootsALittle() {
        // stiffness 220, damping 22: a damping ratio of about 0.74
        var spring = new Spring(Vec3.ZERO, 220, 22);
        float peak = 0;
        for (int frame = 0; frame < 60; frame++) {
            peak = Math.max(peak, spring.step(TARGET, 1 / 120.0).x());
        }
        assertEquals(1, spring.position().x(), 0.01, "settled after half a second");
        assertTrue(peak > 1 && peak < 1.1, "a slight overshoot: " + peak);
        spring.step(TARGET, 2);
        assertTrue(spring.resting(TARGET));
    }

    @Test
    void theGameSpringIsCriticallyDampedAndNeverOvershoots() {
        var spring = game();
        float peak = 0;
        for (int frame = 0; frame < 60; frame++) {
            peak = Math.max(peak, spring.step(TARGET, 1 / 120.0).x());
        }
        assertTrue(peak <= 1.0005, "no overshoot: " + peak);
        assertEquals(1, spring.position().x(), 0.01, "settled after half a second");
    }

    @Test
    void aLongStallStaysStable() {
        var spring = game();
        spring.step(TARGET, 5);
        assertTrue(spring.resting(TARGET), spring.position().toString());
    }

    @Test
    void resetAndNoTime() {
        var spring = game();
        assertEquals(Vec3.ZERO, spring.step(TARGET, 0));
        assertFalse(spring.resting(TARGET));
        spring.reset(TARGET);
        assertTrue(spring.resting(TARGET));
        assertThrows(IllegalArgumentException.class, () -> new Spring(Vec3.ZERO, 0, 1));
    }
}
