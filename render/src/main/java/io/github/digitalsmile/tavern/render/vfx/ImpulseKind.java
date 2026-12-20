package io.github.digitalsmile.tavern.render.vfx;

/// What a screen impulse does to the whole picture (ADR 0067; design system 4 and 6.2: a leader
/// ability's "vignette pulse, chromatic impulse").
public enum ImpulseKind {
    /// The corners darken further, as if the picture drew in on its centre.
    VIGNETTE,
    /// The picture's red and blue are pulled apart towards its edges (High only).
    CHROMATIC
}
