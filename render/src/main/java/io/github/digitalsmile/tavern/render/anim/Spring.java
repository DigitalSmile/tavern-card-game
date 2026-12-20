package io.github.digitalsmile.tavern.render.anim;

import io.github.digitalsmile.tavern.render.math.Vec3;

/// A point that follows a target like a damped spring of unit mass (design system 1.3, `spring-ui`:
/// stiffness 220, damping 22): what hover lifts, the hand's spread, reflow and a dragged card move
/// with (ADR 0045). Stepped by the frame's time; long steps are cut into short ones so it stays
/// stable after a stall.
public final class Spring {

    /// The longest step integrated at once, in seconds.
    static final double MAX_STEP = 1 / 240.0;
    /// Close enough to the target and slow enough to count as at rest.
    static final float REST = 1e-4f;

    private final double stiffness;
    private final double damping;
    private Vec3 position;
    private Vec3 velocity = Vec3.ZERO;

    public Spring(Vec3 start, double stiffness, double damping) {
        if (!(stiffness > 0) || !(damping >= 0)) {
            throw new IllegalArgumentException("stiffness " + stiffness + ", damping " + damping);
        }
        this.position = start;
        this.stiffness = stiffness;
        this.damping = damping;
    }

    public Vec3 position() {
        return position;
    }

    /// Moves `seconds` towards `target` and returns where it is.
    public Vec3 step(Vec3 target, double seconds) {
        double left = Math.max(0, seconds);
        while (left > 0) {
            double dt = Math.min(MAX_STEP, left);
            var force = target.minus(position).times((float) stiffness).minus(velocity.times((float) damping));
            velocity = velocity.plus(force.times((float) dt));
            position = position.plus(velocity.times((float) dt));
            left -= dt;
        }
        return position;
    }

    /// Puts it at `point`, at rest.
    public void reset(Vec3 point) {
        position = point;
        velocity = Vec3.ZERO;
    }

    /// Whether it rests on `target`.
    public boolean resting(Vec3 target) {
        return position.minus(target).length() < REST && velocity.length() < REST;
    }
}
