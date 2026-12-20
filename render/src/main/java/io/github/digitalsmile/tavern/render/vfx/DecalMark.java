package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.nio.ByteBuffer;
import java.util.Objects;

/// A mark on the table now (ADR 0064): the instance `decal.vert` reads, [#STRIDE] bytes —
/// `(x, z, half size, angle)` and `(kind, opacity, age in seconds, seed)`.
public record DecalMark(DecalKind kind, Vec3 centre, float size, float angle, float opacity, float age, float seed) {

    public static final int STRIDE = 32;

    public DecalMark {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(centre, "centre");
    }

    public void put(ByteBuffer out) {
        out.putFloat(centre.x()).putFloat(centre.z()).putFloat(size / 2).putFloat(angle);
        out.putFloat(kind.ordinal()).putFloat(opacity).putFloat(age).putFloat(seed);
    }
}
