package io.github.digitalsmile.tavern.rules.roweffect;

/// Effects that sit on one row of one side for a number of turns ("Spawn Frost on an enemy row for
/// 3 turns"). They act at the start of the row owner's turns, then count down; at 0 they end.
/// Definitions from the client's keyword glossary (dump 14.4.0). The ordinal is hashed; append only.
public enum RowEffect {
    /// Damage the highest-power unit on the row by 2.
    FROST,
    /// Damage the lowest-power unit on the row by 2.
    FOG,
    /// Damage 2 random units on the row by 1.
    RAIN,
    /// Damage all units on the row by 1.
    STORM,
    /// Split 3 damage randomly between the units on the row.
    CATACLYSM,
    /// When the duration runs out, damage all units on the row by 3.
    DRAGONS_DREAM,
    /// Give a random unit on the row Bleeding (2); a unit already Bleeding is damaged by 2 instead
    /// (ADR 0111).
    BLOOD_MOON;

    /// Damage this effect is still expected to deal to a row of `units` units over `turns` more
    /// ticks (no unit dies, nothing is boosted): the AI's estimate of its threat.
    public int expectedDamage(int units, int turns) {
        if (units == 0 || turns <= 0) {
            return 0;
        }
        return switch (this) {
            case FROST, FOG, BLOOD_MOON -> 2 * turns;
            case RAIN -> Math.min(2, units) * turns;
            case STORM -> units * turns;
            case CATACLYSM -> 3 * turns;
            case DRAGONS_DREAM -> 3 * units;
        };
    }
}
