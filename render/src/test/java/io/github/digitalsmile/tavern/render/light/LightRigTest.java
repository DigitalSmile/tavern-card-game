package io.github.digitalsmile.tavern.render.light;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LightRigTest {

    @Test
    void theBlockoutKeyLightComesFromTheLeftAbove() {
        var rig = LightRig.blockout();
        var key = rig.toKey();
        assertEquals(Math.sin(Math.toRadians(55)), key.y(), 1e-5, "elevation 55°");
        assertTrue(key.x() < 0, "azimuth −35°: from the left");
        assertTrue(key.z() > 0, "and the player's side");
        assertTrue(rig.toRim().z() < 0, "the rim light is behind the board");
        assertTrue(rig.key().x() > rig.key().z(), "the key is warm");
        assertTrue(rig.sky().z() > rig.sky().x(), "the sky is cool");
    }

    @Test
    void theRigIsSixFloat4sInTheShadersOrder() {
        var rig = new LightRig(Vec3.of(0, 1, 0), Vec3.of(1, 2, 3), Vec3.of(4, 5, 6), Vec3.of(7, 8, 9),
                Vec3.of(1, 0, 0), Vec3.of(10, 11, 12));
        var out = new float[LightRig.FLOATS + 1];
        rig.put(out, 1);
        assertEquals(0, out[0], "nothing before");
        assertEquals(1, out[2], "toKey.y");
        assertEquals(1, out[5], "key.r");
        assertEquals(0, out[8], "key.w");
        assertEquals(12, out[23], "rim.b");
        assertThrows(IllegalArgumentException.class, () -> new LightRig(Vec3.of(0, 2, 0), rig.key(), rig.sky(),
                rig.ground(), rig.toRim(), rig.rim()));
    }

    @Test
    void coloursAreScaledBytes() {
        var colour = LightRig.rgb(0xFF8000, 0.5);
        assertEquals(0.5f, colour.x(), 1e-6);
        assertEquals(128 / 255f * 0.5f, colour.y(), 1e-6);
        assertEquals(0f, colour.z());
        assertEquals(1f, LightRig.direction(30, 10).length(), 1e-6);
    }
}
