package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/// The camera's shakes (ADR 0063; design system 6.2, "shake scaled by color"): each a swing of the
/// eye and its target across the table, `amplitude` world units at its start, dying away
/// quadratically. Shakes playing at once add up. Deterministic: the same shakes give the same
/// offsets at the same times.
public final class CameraShake {

    /// The swings' frequencies, in hertz: two, so the shake does not trace a line.
    static final double ACROSS = 18;
    static final double ALONG = 13;

    private final List<Playing> shakes = new ArrayList<>();
    private int count;

    private record Playing(float amplitude, double start, double duration, double phase) {
    }

    /// Shakes the camera by `amplitude` from `start` for `duration` seconds of the scene's clock.
    public void add(float amplitude, double start, double duration) {
        shakes.add(new Playing(amplitude, start, duration, 1.7 * ++count));
    }

    /// How far the camera is off its place at `now`; ended shakes are let go.
    public Vec3 offset(double now) {
        shakes.removeIf(s -> now >= s.start() + s.duration());
        var out = Vec3.ZERO;
        for (var s : shakes) {
            if (now < s.start()) {
                continue;
            }
            double seconds = now - s.start();
            double fade = 1 - seconds / s.duration();
            double a = s.amplitude() * fade * fade;
            out = out.plus(Vec3.of(a * Math.sin(2 * Math.PI * ACROSS * seconds + s.phase()), 0,
                    a * 0.6 * Math.sin(2 * Math.PI * ALONG * seconds + 2 * s.phase())));
        }
        return out;
    }

    /// Stops every shake.
    public void clear() {
        shakes.clear();
    }
}
