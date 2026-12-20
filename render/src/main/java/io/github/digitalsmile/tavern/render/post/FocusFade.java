package io.github.digitalsmile.tavern.render.post;

import io.github.digitalsmile.tavern.render.motion.Easing;

/// How far the board has gone out of focus behind a panel (ADR 0067; design system 7: "Mulligan
/// open: board dims 60% and blurs, 300 ms"; "Inspect: DoF on, 220 ms"): 0 sharp, 1 fully blurred
/// and dimmed. It eases in over [#OPEN] when a panel opens and back over [#CLOSE] when it closes,
/// from wherever it is: a panel closed half way open turns back at once. Not scaled by the speed
/// setting, like hover (design system 1.3).
public final class FocusFade {

    /// Seconds to blur the board fully, and to bring it back.
    public static final double OPEN = 0.3;
    public static final double CLOSE = 0.22;

    private boolean on;
    private float from;
    private double changedAt = Double.NEGATIVE_INFINITY;

    /// Whether a panel is over the board from `now` on; returns whether that changed.
    public boolean set(boolean value, double now) {
        if (value == on) {
            return false;
        }
        from = amount(now);
        on = value;
        changedAt = now;
        return true;
    }

    /// Whether a panel is over the board.
    public boolean on() {
        return on;
    }

    /// How far out of focus the board is at `now`, 0..1, `ease-arrive` either way.
    public float amount(double now) {
        float target = on ? 1 : 0;
        if (from == target) {
            return target;
        }
        double t = (now - changedAt) / (on ? OPEN : CLOSE);
        return from + (target - from) * (float) Easing.CUBIC_OUT.apply(t);
    }
}
