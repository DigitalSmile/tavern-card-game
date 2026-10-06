package io.github.digitalsmile.gwent.render.motion;

import java.util.Locale;

/// The easing curves of the motion tokens (design system 1.3): time 0..1 to progress 0..1.
public enum Easing {
    LINEAR,
    /// Things departing.
    CUBIC_IN,
    /// Things coming to rest.
    CUBIC_OUT,
    /// Travel.
    CUBIC_IN_OUT,
    /// A number punch, a badge appearing: overshoots by the back-out constant 1.3, then settles.
    BACK_OUT,
    /// Landing on the board: an easy glide for the first three quarters, then a quartic fall onto
    /// the slot in the last quarter.
    SLAM;

    /// The back-out overshoot of the design system.
    public static final double OVERSHOOT = 1.3;

    /// Progress at time `t`, clamped to 0..1.
    public double apply(double t) {
        double x = Math.clamp(t, 0, 1);
        return switch (this) {
            case LINEAR -> x;
            case CUBIC_IN -> x * x * x;
            case CUBIC_OUT -> 1 - Math.pow(1 - x, 3);
            case CUBIC_IN_OUT -> x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
            case BACK_OUT -> 1 + (OVERSHOOT + 1) * Math.pow(x - 1, 3) + OVERSHOOT * Math.pow(x - 1, 2);
            case SLAM -> x < 0.75 ? 0.8 * CUBIC_OUT.apply(x / 0.75) : 0.8 + 0.2 * Math.pow((x - 0.75) / 0.25, 4);
        };
    }

    /// `cubic-out`, `back-out`, … : the name in `motion.json`.
    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Easing of(String key) {
        for (var easing : values()) {
            if (easing.key().equals(key)) {
                return easing;
            }
        }
        throw new IllegalArgumentException("no easing '" + key + "'");
    }
}
