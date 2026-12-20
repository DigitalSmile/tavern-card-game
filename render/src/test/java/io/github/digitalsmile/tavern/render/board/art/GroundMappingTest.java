package io.github.digitalsmile.tavern.render.board.art;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroundMappingTest {

    /// The prepared plates' painted lanes (board-art.md 4), in pixel rows.
    private static final float[] MELEE_PX = {17, 227};
    private static final float[] RANGED_PX = {239, 449};

    @Test
    void thePlateIsItsPicturesSizeAtTheScale() {
        assertEquals(2752 / GroundMapping.PIXELS_PER_UNIT, GroundMapping.WIDTH, 0.01f);
        assertEquals(1536 / GroundMapping.PIXELS_PER_UNIT, GroundMapping.DEPTH, 0.01f);
    }

    @Test
    void thePaintedLanesLieUnderTheRows() {
        assertLane(MELEE_PX, BoardLayout.MELEE_Z);
        assertLane(RANGED_PX, BoardLayout.RANGED_Z);
    }

    @Test
    void thePlateCoversWhatTheCameraShows() {
        // board-art.md 1: at 16:9 the ground shows z from -3.47 to 3.71 and at most 6.68 to a side.
        assertTrue(GroundMapping.WIDTH / 2 > 6.68f);
        assertTrue(GroundMapping.DEPTH > 3.71f);
    }

    @Test
    void theFarHalfIsTheNearTurnedAboutTheOrigin() {
        assertArrayEquals(new float[]{0.5f, 0}, GroundMapping.uv(0, 0), 1e-6f);
        assertArrayEquals(new float[]{0, 1}, GroundMapping.uv(-GroundMapping.WIDTH / 2, GroundMapping.DEPTH), 1e-6f);
        assertArrayEquals(GroundMapping.uv(1.5f, 2), GroundMapping.uv(-1.5f, -2), 1e-6f);
        assertEquals(1, GroundMapping.uv(-GroundMapping.WIDTH / 2, -1)[0], 1e-6f, "the far half's left is the plate's right");
    }

    @Test
    void pixelsAndWorldAgree() {
        assertEquals(-GroundMapping.WIDTH / 2, GroundMapping.x(0), 1e-6f);
        assertEquals(0, GroundMapping.x(1376), 0.01f);
        var uv = GroundMapping.uv(GroundMapping.x(500), GroundMapping.z(300));
        assertEquals(500 / 2752f, uv[0], 1e-3f);
        assertEquals(300 / 1536f, uv[1], 1e-3f);
    }

    private static void assertLane(float[] px, float rowZ) {
        float from = GroundMapping.z(px[0]);
        float to = GroundMapping.z(px[1]);
        assertEquals(rowZ, (from + to) / 2, 0.02f, "the lane's middle is the row's");
        assertEquals(2 * BoardLayout.ROW_HALF_DEPTH, to - from, 0.02f, "the lane is the row's depth");
    }
}
