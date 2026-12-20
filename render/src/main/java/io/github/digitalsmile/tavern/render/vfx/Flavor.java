package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

/// The flavors of design system 6.1 (ADR 0063): each the palette its effects are drawn in, HDR and
/// premultiplied, brighter than 1 so they bloom. The [EffectLibrary]'s class effects draw their
/// sparks, ribbons, glows and lights in them.
///
/// @param spark the light of its sparks, motes and flashes
/// @param glow  a softer second colour: a sweep, an edge
public enum Flavor {
    /// Steel, arrows, siege: hot sparks.
    PHYSICAL(new Vec3(2.4f, 1.7f, 0.8f), new Vec3(1.2f, 1.0f, 0.75f)),
    FIRE(new Vec3(3.0f, 1.2f, 0.3f), new Vec3(1.8f, 0.7f, 0.2f)),
    FROST(new Vec3(0.9f, 1.8f, 2.8f), new Vec3(0.7f, 1.1f, 1.6f)),
    LIGHTNING(new Vec3(1.6f, 1.9f, 3.2f), new Vec3(1.0f, 1.2f, 2.0f)),
    ARCANE(new Vec3(1.6f, 1.0f, 3.0f), new Vec3(1.1f, 0.8f, 1.8f)),
    POISON(new Vec3(0.9f, 2.6f, 0.6f), new Vec3(0.5f, 1.4f, 0.4f)),
    BLOOD(new Vec3(2.6f, 0.3f, 0.25f), new Vec3(1.4f, 0.2f, 0.15f)),
    NATURE(new Vec3(1.2f, 2.3f, 0.7f), new Vec3(0.8f, 1.4f, 0.5f));

    private final Vec3 spark;
    private final Vec3 glow;

    Flavor(Vec3 spark, Vec3 glow) {
        this.spark = spark;
        this.glow = glow;
    }

    public Vec3 spark() {
        return spark;
    }

    public Vec3 glow() {
        return glow;
    }
}
