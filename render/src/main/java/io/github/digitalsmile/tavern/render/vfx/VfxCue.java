package io.github.digitalsmile.tavern.render.vfx;

import java.util.Objects;

/// An effect asked for on a card (ADR 0063): what a presenter's beat plays when it starts.
///
/// @param effect the class
/// @param flavor its palette
/// @param key    the scene card it plays on
/// @param source the scene card that caused it, on the board ([Anchor#SOURCE], ADR 0064), or
///               [#NO_SOURCE]
/// @param card   the card (the dump's id) whose moment it is, for its effect entry (ADR 0070), or
///               [#NO_CARD] for a class effect alone
public record VfxCue(EffectClass effect, Flavor flavor, int key, int source, int card) {

    /// No source on the board: the layers on a source are not played.
    public static final int NO_SOURCE = -1;
    /// No card's entry: the class effect plays.
    public static final int NO_CARD = -1;

    public VfxCue {
        Objects.requireNonNull(effect, "effect");
        Objects.requireNonNull(flavor, "flavor");
    }

    /// A cue with no source on the board.
    public VfxCue(EffectClass effect, Flavor flavor, int key) {
        this(effect, flavor, key, NO_SOURCE);
    }

    /// A class effect's cue.
    public VfxCue(EffectClass effect, Flavor flavor, int key, int source) {
        this(effect, flavor, key, source, NO_CARD);
    }

    /// This cue as card `value`'s moment.
    public VfxCue withCard(int value) {
        return new VfxCue(effect, flavor, key, source, value);
    }

    /// Whether it has a source on the board.
    public boolean sourced() {
        return source != NO_SOURCE;
    }
}
