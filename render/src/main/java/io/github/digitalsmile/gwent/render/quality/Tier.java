package io.github.digitalsmile.gwent.render.quality;

import java.util.Locale;

/// The quality tiers of the design system (section 10, ADR 0060): each switches a set of the
/// board's render features, which [Quality] holds and which can then be switched one by one.
public enum Tier {
    /// Integrated GPUs: no MSAA, a small shadow map, no bloom.
    LOW,
    /// The default: 4× MSAA, a 2048² shadow map, bloom.
    MEDIUM,
    /// A 4096² shadow map besides Medium's features.
    HIGH;

    /// `low`, `medium` or `high`, any case.
    ///
    /// @throws IllegalArgumentException for another word
    public static Tier parse(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "low" -> LOW;
            case "medium" -> MEDIUM;
            case "high" -> HIGH;
            default -> throw new IllegalArgumentException("no quality " + text + "; low, medium or high");
        };
    }

    /// The word [#parse] reads.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
