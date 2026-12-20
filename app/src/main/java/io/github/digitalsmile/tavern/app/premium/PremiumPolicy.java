package io.github.digitalsmile.tavern.app.premium;

import io.github.digitalsmile.tavern.render.quality.Tier;

import java.util.Locale;

/// Which premium cards play their video on the table (ADR 0072; plan section 8: "off,
/// hovered/inspected/just-played only, or all visible up to the cap"), chosen in the menu; in focus
/// by default (ADR 0074). A card shown whole plays whatever the policy.
public enum PremiumPolicy {

    /// Every card shows its still.
    OFF,
    /// The hovered card and the cards an effect plays on (one just played, a target hit), for a
    /// while after.
    FOCUSED,
    /// Every face-up card, the nearest first, up to the quality's cap.
    ALL;

    /// `off`, `focused` or `all`, any case.
    ///
    /// @throws IllegalArgumentException for another word
    public static PremiumPolicy parse(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "off", "none" -> OFF;
            case "focused", "focus", "hover" -> FOCUSED;
            case "all", "visible" -> ALL;
            default -> throw new IllegalArgumentException("no premium policy " + text + "; off, focused or all");
        };
    }

    /// The word [#parse] reads.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// This policy as `tier` allows it: Low plays the focused cards at most (design system 10,
    /// "premium hover-only").
    public PremiumPolicy under(Tier tier) {
        return tier == Tier.LOW && this == ALL ? FOCUSED : this;
    }
}
