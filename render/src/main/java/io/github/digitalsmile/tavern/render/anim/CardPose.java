package io.github.digitalsmile.tavern.render.anim;

import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;

/// Where a card is and how it is turned: its centre, its pitch (a turn about the x axis: -90° lies
/// face up on the surface, +90° face down) and a uniform scale. Every pose of the board is one of
/// these, so two poses interpolate through the angle and a flip turns over instead of collapsing,
/// as interpolated matrices would (ADR 0044).
public record CardPose(Vec3 position, double pitch, float scale) {

    public CardPose {
        Objects.requireNonNull(position, "position");
    }

    public static CardPose of(Vec3 position, double pitch) {
        return new CardPose(position, pitch, 1);
    }

    /// Card space to world space.
    public Mat4 matrix() {
        var pose = Mat4.translation(position).times(Mat4.rotationX(pitch));
        return scale == 1 ? pose : pose.times(Mat4.scaling(scale));
    }

    /// The pose a fraction `t` of the way from `from` to `to`, raised by an arc that peaks at `arc`
    /// world units half way and is zero at both ends.
    public static CardPose lerp(CardPose from, CardPose to, double t, float arc) {
        float s = (float) t;
        var position = from.position.plus(to.position.minus(from.position).times(s));
        if (arc != 0) {
            position = position.plus(new Vec3(0, (float) (arc * 4 * t * (1 - t)), 0));
        }
        return new CardPose(position, from.pitch + (to.pitch - from.pitch) * t, from.scale + (to.scale - from.scale) * s);
    }

    public CardPose scaled(float factor) {
        return new CardPose(position, pitch, scale * factor);
    }

    /// This pose `lift` world units up along the card's face normal.
    public CardPose lifted(float lift) {
        if (lift == 0) {
            return this;
        }
        var normal = Mat4.rotationX(pitch).transformDirection(new Vec3(0, 0, 1));
        return new CardPose(position.plus(normal.times(lift)), pitch, scale);
    }
}
