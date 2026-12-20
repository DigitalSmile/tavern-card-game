package io.github.digitalsmile.tavern.render.light;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShadowFrustumTest {

    @Test
    void theBoxFillsTheShadowMapAndItsDepth() {
        var frustum = ShadowFrustum.board(LightRig.blockout().toKey());
        var clip = frustum.viewProjection();
        double minX = 1;
        double maxX = -1;
        double minZ = 1;
        double maxZ = 0;
        for (int corner = 0; corner < 8; corner++) {
            var min = ShadowFrustum.BOARD_MIN;
            var max = ShadowFrustum.BOARD_MAX;
            var p = clip.project(new Vec3((corner & 1) == 0 ? min.x() : max.x(), (corner & 2) == 0 ? min.y() : max.y(),
                    (corner & 4) == 0 ? min.z() : max.z()));
            assertTrue(Math.abs(p.x()) <= 1.0001 && Math.abs(p.y()) <= 1.0001, "inside the map: " + p);
            assertTrue(p.z() >= -1e-4 && p.z() <= 1.0001, "inside the depth range: " + p);
            minX = Math.min(minX, p.x());
            maxX = Math.max(maxX, p.x());
            minZ = Math.min(minZ, p.z());
            maxZ = Math.max(maxZ, p.z());
        }
        assertEquals(-1, minX, 1e-4, "tight");
        assertEquals(1, maxX, 1e-4);
        assertEquals(0, minZ, 1e-4);
        assertEquals(1, maxZ, 1e-4);
    }

    @Test
    void whatIsNearerTheLightIsShallower() {
        var toLight = LightRig.blockout().toKey();
        var clip = ShadowFrustum.board(toLight).viewProjection();
        var ground = clip.project(Vec3.of(0, 0, 0));
        var lifted = clip.project(Vec3.of(0, 0, 0).plus(toLight.times(0.5f)));
        assertTrue(lifted.z() < ground.z(), "a card above the board is in front of it");
        assertEquals(ground.x(), lifted.x(), 1e-4, "along the light, the same texel");
        assertEquals(ground.y(), lifted.y(), 1e-4);
    }

    @Test
    void aLightStraightAboveStillHasAnUp() {
        var clip = ShadowFrustum.covering(Vec3.of(0, 1, 0), Vec3.of(-1, 0, -1), Vec3.of(1, 1, 1)).viewProjection();
        var centre = clip.project(Vec3.of(0, 0.5, 0));
        assertEquals(0, centre.x(), 1e-5);
        assertEquals(0, centre.y(), 1e-5);
    }
}
