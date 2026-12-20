package io.github.digitalsmile.tavern.render.particle;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;

/// A burst asked for at a time of the scene's clock (ADR 0061): `emitter` at `origin`, made from
/// `seed`, once the clock reaches `at`.
public record Emission(Emitter emitter, Vec3 origin, double at, long seed) {

    public Emission {
        Objects.requireNonNull(emitter, "emitter");
        Objects.requireNonNull(origin, "origin");
    }
}
