package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;

/// A colour a sign is painted in, and how much it glows: lit by the board's rig, plus `glow` times
/// itself as light of its own.
public record Paint(Vec3 colour, float glow) {

    public Paint {
        Objects.requireNonNull(colour, "colour");
        if (glow < 0) {
            throw new IllegalArgumentException("glow " + glow);
        }
    }

    public static Paint of(Vec3 colour) {
        return new Paint(colour, 0);
    }
}
