package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Light;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PointLightsTest {

    private static final Positions AT_ORIGIN = (key, _) -> key < 100 ? Optional.of(new Vec3(key, 0, 0)) : Optional.empty();

    @Test
    void aLightShinesOverItsCardAndDiesAway() {
        var lights = new PointLights();
        lights.add(1, new Light(new Vec3(2, 1, 0), 1.5f, 0.3f, 0.1, 0.4), 10, 1);
        assertEquals(0, lights.at(10.05, AT_ORIGIN).size(), "not before it starts");
        var first = lights.at(10.1, AT_ORIGIN).getFirst();
        assertEquals(new Vec3(1, 0.3f, 0), first.position(), "over its card");
        assertEquals(new Vec3(2, 1, 0), first.colour(), "at full colour");
        assertEquals(1.5f, first.radius());
        assertEquals(0.5f, lights.at(10.3, AT_ORIGIN).getFirst().colour().x(), 1e-4, "(1 - t)² halfway: 2 × 0.25");
        assertEquals(0, lights.at(10.5, AT_ORIGIN).size(), "over");
    }

    @Test
    void atMostEightTheBrightestAndNoneOverAMissingCard() {
        var lights = new PointLights();
        for (int i = 0; i < 12; i++) {
            lights.add(i, new Light(new Vec3(i + 1, 0, 0), 1, 0, 0, 1), 0, 1);
        }
        lights.add(500, new Light(new Vec3(99, 0, 0), 1, 0, 0, 1), 0, 1);
        var shining = lights.at(0, AT_ORIGIN);
        assertEquals(PointLights.MAX, shining.size());
        assertEquals(12, shining.getFirst().colour().x(), "the brightest first; the one over no card is out");
        assertTrue(shining.stream().allMatch(light -> light.colour().x() >= 5));
    }
}
