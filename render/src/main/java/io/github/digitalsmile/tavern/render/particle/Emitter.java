package io.github.digitalsmile.tavern.render.particle;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.SplittableRandom;

/// A burst of particles as data (ADR 0061; design system 6, "an effect is data"): where they start,
/// how they move, how big and bright they are. [#burst] makes them from a seed, so the same burst
/// is the same particles every time.
///
/// A particle starts on `shape` around the origin and moves outward at `radial`, up at `rise`, plus
/// a random direction at `jitter`; gravity pulls it down and drag slows it; it bounces off the
/// table, losing most of its speed.
///
/// @param shape   where the particles start
/// @param width   the shape's size across x, in world units
/// @param depth   across z
/// @param count   how many a burst makes at full quality
/// @param life    how long each lives, in seconds
/// @param radial  how fast each moves outward, in units a second
/// @param rise    how fast each moves up
/// @param jitter  how fast each moves in a random direction besides
/// @param gravity how fast they fall, in units a second squared
/// @param drag    how much of their speed they lose a second
/// @param size    a side of each quad at birth, in world units
/// @param grow    how much bigger each is at the end of its life
/// @param colour  their light, HDR and premultiplied
/// @param opacity how much they hide what is behind them: 0 adds light alone (sparks, motes), more
///                covers (dust, smoke)
/// @param stretch how far each is drawn out along its motion, in seconds of it: 0 round, more a
///                streak (rain, ADR 0069)
public record Emitter(EmitterShape shape, float width, float depth, int count, Range life, Range radial, Range rise,
                      float jitter, float gravity, float drag, Range size, float grow, Vec3 colour, float opacity,
                      float stretch) {

    public Emitter {
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(life, "life");
        Objects.requireNonNull(radial, "radial");
        Objects.requireNonNull(rise, "rise");
        Objects.requireNonNull(size, "size");
        Objects.requireNonNull(colour, "colour");
        if (width < 0 || depth < 0 || count < 1 || !(life.min() > 0) || !(size.min() > 0) || jitter < 0 || drag < 0
                || !(grow > 0) || !(opacity >= 0 && opacity <= 1) || !(stretch >= 0)) {
            throw new IllegalArgumentException("not an emitter: " + shape + " " + width + "×" + depth + ", " + count
                    + " particles, life " + life + ", size " + size + ", jitter " + jitter + ", drag " + drag + ", grow "
                    + grow + ", opacity " + opacity + ", stretch " + stretch);
        }
    }

    /// An emitter of round particles.
    public Emitter(EmitterShape shape, float width, float depth, int count, Range life, Range radial, Range rise,
                   float jitter, float gravity, float drag, Range size, float grow, Vec3 colour, float opacity) {
        this(shape, width, depth, count, life, radial, rise, jitter, gravity, drag, size, grow, colour, opacity, 0);
    }

    /// This emitter making `value` particles a burst.
    public Emitter withCount(int value) {
        return new Emitter(shape, width, depth, value, life, radial, rise, jitter, gravity, drag, size, grow, colour,
                opacity, stretch);
    }

    /// The particles of one burst at `origin`: [#count] of them times `share` (a quality tier's
    /// share, 0 to 1), at least one, drawn from `seed`.
    public List<Particle> burst(Vec3 origin, long seed, float share) {
        if (!(share > 0 && share <= 1)) {
            throw new IllegalArgumentException("a share of " + share);
        }
        var random = new SplittableRandom(seed);
        int made = Math.max(1, Math.round(count * share));
        var out = new ArrayList<Particle>(made);
        for (int i = 0; i < made; i++) {
            double angle = random.nextDouble(Math.PI * 2);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            var offset = switch (shape) {
                case POINT -> Vec3.ZERO;
                case RING -> new Vec3(cos * width / 2, 0, sin * depth / 2);
                case DISC -> {
                    float r = (float) Math.sqrt(random.nextDouble());
                    yield new Vec3(cos * r * width / 2, 0, sin * r * depth / 2);
                }
                case FRAME -> frame(random.nextFloat());
            };
            var outward = offset.length() > 1e-6f ? new Vec3(offset.x(), 0, offset.z()).normalized() : new Vec3(cos, 0, sin);
            var velocity = outward.times(radial.sample(random))
                    .plus(Vec3.UP.times(rise.sample(random)))
                    .plus(direction(random).times(jitter));
            out.add(new Particle(origin.plus(offset), velocity, life.sample(random), size.sample(random), grow, drag,
                    gravity, colour, opacity, stretch));
        }
        return out;
    }

    /// The point `along` (0 to 1) the rectangle's outline, from its top left corner clockwise.
    private Vec3 frame(float along) {
        float perimeter = 2 * (width + depth);
        float d = along * perimeter;
        float hw = width / 2;
        float hd = depth / 2;
        if (d < width) {
            return new Vec3(-hw + d, 0, -hd);
        }
        d -= width;
        if (d < depth) {
            return new Vec3(hw, 0, -hd + d);
        }
        d -= depth;
        if (d < width) {
            return new Vec3(hw - d, 0, hd);
        }
        d -= width;
        return new Vec3(-hw, 0, hd - d);
    }

    /// A direction drawn uniformly over the sphere.
    private static Vec3 direction(SplittableRandom random) {
        double z = random.nextDouble(-1, 1);
        double angle = random.nextDouble(Math.PI * 2);
        double r = Math.sqrt(1 - z * z);
        return Vec3.of(r * Math.cos(angle), z, r * Math.sin(angle));
    }
}
