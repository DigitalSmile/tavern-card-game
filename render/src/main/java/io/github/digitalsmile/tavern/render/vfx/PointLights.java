package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer.Light;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/// The effects' point lights (ADR 0064; design system 4, "dynamic lights: forward, up to 8"): each
/// over its card, following it, at full colour when it starts and dying away quadratically. At most
/// [#MAX] shine at once, the brightest.
public final class PointLights {

    /// The lights the shaders take.
    public static final int MAX = 8;

    private final List<Playing> lights = new ArrayList<>();

    private record Playing(int key, Light light, double start, double duration) {
    }

    /// Lights `light` over the card with `key` from `start` (plus its own start times `scale`) for
    /// its duration times `scale`.
    public void add(int key, Light light, double start, double scale) {
        Objects.requireNonNull(light, "light");
        lights.add(new Playing(key, light, start + light.at() * scale, light.duration() * scale));
    }

    /// The lights shining at `now`, the brightest first, at most [#MAX]; ended ones are let go, and
    /// a light whose card is gone goes out.
    public List<PointLight> at(double now, Positions positions) {
        lights.removeIf(p -> now >= p.start() + p.duration());
        var out = new ArrayList<PointLight>();
        for (var p : lights) {
            if (now < p.start()) {
                continue;
            }
            double t = (now - p.start()) / p.duration();
            float fade = (float) ((1 - t) * (1 - t));
            var light = p.light();
            positions.of(p.key(), now).ifPresent(at -> out.add(new PointLight(at.plus(new Vec3(0, light.lift(), 0)),
                    light.colour().times(fade), light.radius())));
        }
        out.sort(Comparator.comparingDouble(PointLight::brightness).reversed());
        return out.size() > MAX ? List.copyOf(out.subList(0, MAX)) : out;
    }

    public void clear() {
        lights.clear();
    }
}
