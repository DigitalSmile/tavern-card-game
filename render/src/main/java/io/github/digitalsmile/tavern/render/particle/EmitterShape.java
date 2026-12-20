package io.github.digitalsmile.tavern.render.particle;

/// Where on the table an emitter's particles start, around its origin (ADR 0061). Every shape lies
/// on the xz plane, `width` across x and `depth` across z; a particle's outward direction is from
/// the origin to where it starts.
public enum EmitterShape {
    /// All at the origin; outward is a random direction on the table.
    POINT,
    /// On the outline of an ellipse.
    RING,
    /// Anywhere inside an ellipse.
    DISC,
    /// On the outline of a rectangle: a card's edges.
    FRAME
}
