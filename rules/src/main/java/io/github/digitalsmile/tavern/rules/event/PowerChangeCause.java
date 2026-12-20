package io.github.digitalsmile.tavern.rules.event;

/// Why a power or armor value changed; drives the view's clip choice. Not hashed; order free.
public enum PowerChangeCause {
    /// The card left the board and returned to its base value.
    RESET,
    /// Damage (armor absorbs first, then power).
    DAMAGE,
    /// A boost (power) or armor gain.
    BOOST,
    /// Power set to a value (including "reset the power of a unit").
    SET,
    /// Damage healed back to base power.
    HEAL
}
