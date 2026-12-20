package io.github.digitalsmile.tavern.render.vfx;

/// How a ribbon runs (ADR 0064; design system 4, "ribbons and trails").
public enum RibbonKind {
    /// From the source card to the target along an arc: a damage's projectile.
    PROJECTILE,
    /// Behind the target card as it travels, along its own path: a summon's flight, a seize's pull.
    TRAIL
}
