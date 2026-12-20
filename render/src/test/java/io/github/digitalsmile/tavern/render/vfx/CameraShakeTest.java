package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraShakeTest {

    @Test
    void aShakeSwingsWithinItsAmplitudeAndDiesAway() {
        var shake = new CameraShake();
        shake.add(0.025f, 1, 0.2);
        assertEquals(Vec3.ZERO, shake.offset(0.9), "not yet");
        float most = 0;
        for (double t = 1; t < 1.2; t += 0.004) {
            var offset = shake.offset(t);
            most = Math.max(most, Math.abs(offset.x()));
            assertTrue(offset.length() <= 0.025f * 1.17f + 1e-6, "within its amplitude: " + offset);
            assertEquals(0, offset.y(), "across the table, not up");
        }
        assertTrue(most > 0.01f, "it swings: " + most);
        assertEquals(Vec3.ZERO, shake.offset(1.2), "over");
    }

    @Test
    void theSameShakesGiveTheSameOffsets() {
        var a = new CameraShake();
        var b = new CameraShake();
        a.add(0.01f, 0, 0.18);
        b.add(0.01f, 0, 0.18);
        assertEquals(a.offset(0.05), b.offset(0.05));
    }
}
