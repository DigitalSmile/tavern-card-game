package io.github.digitalsmile.tavern.render.math;

import java.util.Objects;

/// A half-line from `origin` along `direction` (length 1): what a pointer position becomes for
/// picking.
public record Ray(Vec3 origin, Vec3 direction) {

    public Ray {
        Objects.requireNonNull(origin, "origin");
        direction = direction.normalized();
    }

    /// The point `distance` along the ray.
    public Vec3 at(float distance) {
        return origin.plus(direction.times(distance));
    }
}
