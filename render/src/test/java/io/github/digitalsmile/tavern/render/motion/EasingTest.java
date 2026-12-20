package io.github.digitalsmile.tavern.render.motion;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EasingTest {

    @ParameterizedTest
    @EnumSource(Easing.class)
    void everyCurveRunsFromZeroToOneAndClamps(Easing easing) {
        assertEquals(0, easing.apply(0), 1e-12);
        assertEquals(1, easing.apply(1), 1e-12);
        assertEquals(0, easing.apply(-1), 1e-12);
        assertEquals(1, easing.apply(2), 1e-12);
        assertEquals(easing, Easing.of(easing.key()));
    }

    @Test
    void shapes() {
        assertTrue(Easing.CUBIC_IN.apply(0.5) < 0.5, "in starts slow");
        assertTrue(Easing.CUBIC_OUT.apply(0.5) > 0.5, "out ends slow");
        assertEquals(0.5, Easing.CUBIC_IN_OUT.apply(0.5), 1e-12);
        double peak = 0;
        for (int i = 0; i <= 100; i++) {
            peak = Math.max(peak, Easing.BACK_OUT.apply(i / 100.0));
        }
        assertTrue(peak > 1.05, "back-out overshoots: " + peak);
        assertEquals(0.8, Easing.SLAM.apply(0.75), 1e-12, "the glide covers four fifths");
        assertTrue(Easing.SLAM.apply(0.95) - Easing.SLAM.apply(0.9) > Easing.SLAM.apply(0.8) - Easing.SLAM.apply(0.75),
                "the slam speeds up into the slot");
    }

    @Test
    void keysAreKebabCase() {
        assertEquals("cubic-in-out", Easing.CUBIC_IN_OUT.key());
        assertThrows(IllegalArgumentException.class, () -> Easing.of("bounce"));
    }
}
