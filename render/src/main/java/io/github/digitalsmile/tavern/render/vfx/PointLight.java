package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;

/// A point light shining now (ADR 0064): where, its colour times its intensity, and how far it
/// reaches.
public record PointLight(Vec3 position, Vec3 colour, float radius) {

    public PointLight {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(colour, "colour");
    }

    /// Its brightness, for keeping the brightest when there are too many.
    public float brightness() {
        return Math.max(colour.x(), Math.max(colour.y(), colour.z())) * radius;
    }
}
