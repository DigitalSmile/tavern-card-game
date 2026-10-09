package io.github.digitalsmile.gwent.rules.status;

/// Statuses a board unit can carry (keyword definitions of the client, M2).
///
/// Stored as a bit mask per instance in `GameState`; the ordinal is the bit index and part of
/// the state hash, so append new constants at the end only.
public enum Status {
    /// Blocks the next instance of damage dealt to the unit, then disappears.
    SHIELD,
    /// Disables the unit's abilities (orders, deathwish, ongoing triggers).
    LOCK,
    /// The card is removed from the game (banished) when it leaves the battlefield.
    DOOMED,
    /// The unit's Order can be used on the turn it was placed on the battlefield.
    ZEAL,
    /// The unit cannot gain other statuses (Bleeding and Vitality included).
    VEIL,
    /// The unit stays on the battlefield at the end of the round, then loses this status.
    RESILIENCE,
    /// No effect of its own; Disloyal cards gain it, other cards react to it.
    SPYING,
    /// Receiving a second Poison destroys the unit.
    POISON,
    /// The unit cannot be picked by a choice ("manually targeted"); random picks still hit it.
    IMMUNITY,
    /// The opponent cannot pick the other cards on this unit's row with a choice (ADR 0028); the
    /// Defender itself and random picks still can.
    DEFENDER,
    /// At the end of its controller's turn the unit takes damage equal to its base power, then loses this
    /// status (`Rupture`, Tyrggvi Tuirseach).
    RUPTURE;

    /// The status's bit in a mask.
    public int bit() {
        return 1 << ordinal();
    }

    /// Whether `mask` contains this status.
    public boolean in(int mask) {
        return (mask & bit()) != 0;
    }

    /// Mask of the given statuses.
    public static int mask(Status... statuses) {
        int mask = 0;
        for (var status : statuses) {
            mask |= status.bit();
        }
        return mask;
    }
}
