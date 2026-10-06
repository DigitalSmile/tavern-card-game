package io.github.digitalsmile.gwent.render.vfx;

import java.util.Objects;

/// An effect asked for on a card (ADR 0063): what a presenter's beat plays when it starts.
///
/// @param effect the class
/// @param flavor its palette
/// @param key    the scene card it plays on
public record VfxCue(EffectClass effect, Flavor flavor, int key) {

    public VfxCue {
        Objects.requireNonNull(effect, "effect");
        Objects.requireNonNull(flavor, "flavor");
    }
}
