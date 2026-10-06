package io.github.digitalsmile.gwent.render.vfx;

import java.util.Objects;

/// An effect asked for on a card (ADR 0063): what a presenter's beat plays when it starts.
///
/// @param effect the class
/// @param flavor its palette
/// @param key    the scene card it plays on
/// @param source the scene card that caused it, on the board ([Anchor#SOURCE], ADR 0064), or
///               [#NO_SOURCE]
public record VfxCue(EffectClass effect, Flavor flavor, int key, int source) {

    /// No source on the board: the layers on a source are not played.
    public static final int NO_SOURCE = -1;

    public VfxCue {
        Objects.requireNonNull(effect, "effect");
        Objects.requireNonNull(flavor, "flavor");
    }

    /// A cue with no source on the board.
    public VfxCue(EffectClass effect, Flavor flavor, int key) {
        this(effect, flavor, key, NO_SOURCE);
    }

    /// Whether it has a source on the board.
    public boolean sourced() {
        return source != NO_SOURCE;
    }
}
