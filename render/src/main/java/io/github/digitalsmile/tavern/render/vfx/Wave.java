package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;

/// A shockwave now (ADR 0064): its centre on the table, its ring's radius in world units, and how
/// strongly it bends the picture, a share of the screen's height.
public record Wave(Vec3 centre, float radius, float strength) {

    public Wave {
        Objects.requireNonNull(centre, "centre");
    }
}
