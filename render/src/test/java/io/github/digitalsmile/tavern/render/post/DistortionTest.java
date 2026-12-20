package io.github.digitalsmile.tavern.render.post;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Wave;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DistortionTest {

    @Test
    void wavesAreSeenThroughTheCamera() {
        var camera = BoardLayout.camera();
        var centre = new Vec3(0.5f, 0, 1);
        var uniforms = Distortion.uniforms(List.of(new Wave(centre, 1, 0.02f), new Wave(Vec3.ZERO, 0.5f, 0.01f)), camera,
                16 / 9.0);
        assertEquals(Distortion.FLOATS, uniforms.length);
        assertEquals(16 / 9f, uniforms[0], 1e-6);
        assertEquals(2, uniforms[1]);
        var screen = camera.screen(centre, 16 / 9.0);
        assertEquals(screen.x(), uniforms[4], 1e-6);
        assertEquals(screen.y(), uniforms[5], 1e-6);
        assertTrue(uniforms[6] > 0.05f && uniforms[6] < 0.5f, "a unit on the table is a share of the screen: " + uniforms[6]);
        assertTrue(uniforms[10] < uniforms[6], "a smaller wave is a smaller ring");
        assertEquals(0.02f, uniforms[7]);
        assertEquals(0, Distortion.uniforms(List.of(), camera, 1)[1], "none");
    }
}
