package io.github.digitalsmile.tavern.render.vfx;

/// Which card of a [VfxCue] a layer plays on (ADR 0064): the one the effect is about, or the one
/// that caused it (a damage's windup on its source). A layer on a source the cue does not have, or
/// that is not on the table, is not played.
public enum Anchor {
    TARGET,
    SOURCE
}
