package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Optional;

/// Where the scene draws a card (ADR 0064): its centre at a time of the scene's clock, or empty when
/// it is not on the table. A time in the past is answered from the card's clip while it runs, else
/// with where it is now.
@FunctionalInterface
public interface Positions {

    Optional<Vec3> of(int key, double time);
}
