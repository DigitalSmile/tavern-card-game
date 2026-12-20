package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.List;
import java.util.Objects;

/// A ribbon as it is now (ADR 0064): its points from the tail to the head, its light and its width at
/// the head; it tapers to nothing at the tail, and `fade` dims all of it (1 full, 0 gone).
public record RibbonPath(List<Vec3> points, Vec3 colour, float width, float fade) {

    public RibbonPath {
        points = List.copyOf(points);
        Objects.requireNonNull(colour, "colour");
        if (points.size() < 2) {
            throw new IllegalArgumentException("a ribbon has at least two points");
        }
    }
}
