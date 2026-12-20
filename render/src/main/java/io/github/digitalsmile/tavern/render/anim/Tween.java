package io.github.digitalsmile.tavern.render.anim;

import io.github.digitalsmile.tavern.render.motion.Easing;

import java.util.Objects;

/// A card on its way: from a pose to wherever its target is now, over `duration` seconds from
/// `start`, along `easing`, raised by `arc` half way. The end is read every frame, so a target that
/// moves meanwhile (a row reflowing, a hover lift) is where the card lands. An easing that
/// overshoots (back-out) carries the card past the target and back.
public record Tween(CardPose from, double start, double duration, Easing easing, float arc) {

    public Tween {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(easing, "easing");
        if (!(duration > 0)) {
            throw new IllegalArgumentException("a tween lasts, not " + duration);
        }
    }

    /// The pose at `now` on the way to `to`: `from` before the start, `to` from the end on.
    public CardPose at(double now, CardPose to) {
        double t = (now - start) / duration;
        if (t <= 0) {
            return from;
        }
        if (t >= 1) {
            return to;
        }
        return CardPose.lerp(from, to, easing.apply(t), arc);
    }

    public boolean done(double now) {
        return now >= end();
    }

    public double end() {
        return start + duration;
    }
}
