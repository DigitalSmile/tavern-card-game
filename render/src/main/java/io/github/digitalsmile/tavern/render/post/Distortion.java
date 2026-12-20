package io.github.digitalsmile.tavern.render.post;

import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Ripples;
import io.github.digitalsmile.tavern.render.vfx.Wave;

import java.util.List;

/// The distortion pass's uniforms (ADR 0064; `distort.frag`): the shockwaves seen through the camera,
/// each its centre in uv, its ring's radius in screen heights and its strength.
public final class Distortion {

    /// How thick a ring is, half of it, in screen heights.
    static final float THICKNESS = 0.035f;
    /// The floats the shader takes: the frame, then [Ripples#MAX] waves.
    public static final int FLOATS = 4 + 4 * Ripples.MAX;

    private Distortion() {
    }

    /// `waves` (at most [Ripples#MAX]) through `view` on a screen of `aspect`, in `distort.frag`'s
    /// order.
    public static float[] uniforms(List<Wave> waves, Camera view, double aspect) {
        var out = new float[FLOATS];
        int count = Math.min(waves.size(), Ripples.MAX);
        out[0] = (float) aspect;
        out[1] = count;
        out[2] = THICKNESS;
        for (int i = 0; i < count; i++) {
            var wave = waves.get(i);
            var centre = view.screen(wave.centre(), aspect);
            var edge = view.screen(wave.centre().plus(new Vec3(wave.radius(), 0, 0)), aspect);
            double dx = (edge.x() - centre.x()) * aspect;
            double dy = edge.y() - centre.y();
            int at = 4 + 4 * i;
            out[at] = centre.x();
            out[at + 1] = centre.y();
            out[at + 2] = (float) Math.hypot(dx, dy);
            out[at + 3] = wave.strength();
        }
        return out;
    }
}
