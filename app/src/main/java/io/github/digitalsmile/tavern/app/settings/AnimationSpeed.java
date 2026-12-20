package io.github.digitalsmile.tavern.app.settings;

import java.util.Locale;

/// How fast a match's clips play (design system 1.3, "animation speed"; ADR 0097): the factor the
/// motion tokens divide their durations by.
public enum AnimationSpeed {
    /// As designed.
    NORMAL(1.0),
    /// Half as fast again.
    FAST(1.5),
    /// Twice as fast, the fastest the design allows.
    FASTEST(2.0);

    private final double factor;

    AnimationSpeed(double factor) {
        this.factor = factor;
    }

    public double factor() {
        return factor;
    }

    /// `1×`, `1.5×`, `2×`.
    public String label() {
        return (factor == Math.rint(factor) ? String.valueOf((int) factor) : String.valueOf(factor)) + "×";
    }

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// `normal`, `fast` or `fastest`.
    public static AnimationSpeed parse(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "normal" -> NORMAL;
            case "fast" -> FAST;
            case "fastest" -> FASTEST;
            default -> throw new IllegalArgumentException("no animation speed " + text + "; normal, fast or fastest");
        };
    }
}
