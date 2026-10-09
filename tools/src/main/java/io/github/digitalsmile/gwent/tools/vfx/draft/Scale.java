package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.vfx.card.Budget;

/// How large a drafted effect is (ADR 0140), by its card's budget (design system 6.5).
///
/// @param budget its budget
/// @param counts how many times a bronze card's particles it throws
/// @param start  when its layers begin, seconds after the cue: a leader's after the flare has risen
/// @param lit    whether it adds a light of its own
public record Scale(Budget budget, float counts, float start, boolean lit) {

    public static final Scale BRONZE = new Scale(Budget.BRONZE, 1, 0.05f, false);
    public static final Scale GOLD = new Scale(Budget.GOLD, 1.5f, 0.1f, true);
    public static final Scale LEADER = new Scale(Budget.LEADER, 2, 0.2f, true);

    /// The scale of `budget`.
    public static Scale of(Budget budget) {
        return switch (budget) {
            case BRONZE -> BRONZE;
            case GOLD -> GOLD;
            case LEADER -> LEADER;
        };
    }

    /// `bronze` particles at this scale.
    public int count(int bronze) {
        return Math.round(bronze * counts);
    }

    /// `offset` seconds after this scale's start.
    public float at(float offset) {
        return start + offset;
    }

    public boolean leader() {
        return budget == Budget.LEADER;
    }
}
