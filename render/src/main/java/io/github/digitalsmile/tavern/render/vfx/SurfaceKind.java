package io.github.digitalsmile.tavern.render.vfx;

/// What a card-surface track does to a card over its time (ADR 0063; design system 5,
/// `card_surface`'s "flash", "dissolve" and the sweeps), `t` running from 0 to 1.
public enum SurfaceKind {
    /// A rim and wash of light, from full to nothing: (1 − t)².
    FLASH,
    /// A glow that rises and falls: sin(πt).
    GLOW,
    /// The card burns away from 0 to 1 with a glowing edge, and stays gone after.
    DISSOLVE,
    /// The card forms, a dissolve from 1 to 0.
    MATERIALIZE,
    /// A band of light up the card from its bottom to its top.
    SWEEP,
    /// The card shaken sideways, dying away.
    JOLT
}
