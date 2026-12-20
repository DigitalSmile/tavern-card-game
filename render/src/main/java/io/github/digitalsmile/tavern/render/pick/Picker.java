package io.github.digitalsmile.tavern.render.pick;

import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.math.Ray;

import java.util.List;
import java.util.Optional;

/// Which card a ray meets first (plan section 4, `:render` picking).
///
/// Each card is tested in its own space, through the inverse of the same model matrix the GPU draws
/// it with, against its rounded outline in the mid-plane: the card is thin enough that the rim does
/// not matter for a pointer.
public final class Picker {

    private static final float HALF_WIDTH = CardMesh.WIDTH / 2;
    private static final float HALF_HEIGHT = CardMesh.HEIGHT / 2;
    private static final float RADIUS = CardMesh.CORNER_RADIUS;

    private Picker() {
    }

    /// The nearest card `ray` meets in front of its origin, or empty.
    public static Optional<Hit> pick(Ray ray, List<CardInstance> instances) {
        Hit best = null;
        for (var index = 0; index < instances.size(); index++) {
            var distance = distance(ray, instances.get(index));
            if (distance >= 0 && (best == null || distance < best.distance())) {
                best = new Hit(index, distance);
            }
        }
        return Optional.ofNullable(best);
    }

    /// How far along `ray` it meets the card, in world units, or -1 when it misses.
    static float distance(Ray ray, CardInstance card) {
        var inverse = card.model().inverse();
        var origin = inverse.transformPoint(ray.origin());
        var direction = inverse.transformDirection(ray.direction());
        if (Math.abs(direction.z()) < 1e-6f) {
            return -1;
        }
        var t = -origin.z() / direction.z();
        if (t < 0) {
            return -1;
        }
        var local = origin.plus(direction.times(t));
        var x = Math.abs(local.x());
        var y = Math.abs(local.y());
        if (x > HALF_WIDTH || y > HALF_HEIGHT) {
            return -1;
        }
        var cornerX = x - (HALF_WIDTH - RADIUS);
        var cornerY = y - (HALF_HEIGHT - RADIUS);
        if (cornerX > 0 && cornerY > 0 && cornerX * cornerX + cornerY * cornerY > RADIUS * RADIUS) {
            return -1;
        }
        // Measured in the world: a scaled card's own units are not the world's.
        return card.model().transformPoint(local).minus(ray.origin()).length();
    }

    /// The card at `index` of the list picked from, `distance` along the ray.
    public record Hit(int index, float distance) {
    }
}
