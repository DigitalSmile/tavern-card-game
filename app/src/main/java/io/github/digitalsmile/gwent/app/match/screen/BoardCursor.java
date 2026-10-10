package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.render.Cursor;

import java.util.Locale;

/// The pointer's shape over the board (ADR 0135), from what a press would do there. The match's stage
/// wears [#className()], and `match.css` gives the board's layers that cursor: Goldberry reads the
/// cursor off the box the pointer is over.
///
/// The shapes are Goldberry's CSS cursors, drawn with the owner's pictures in `assets-local/cursors` since
/// ADR 0164 (the platform's own without them). A drag turns `grab` into `grabbing`: the box holding the
/// pointer takes the stage's new class.
public enum BoardCursor {

    DEFAULT(Cursor.DEFAULT),
    /// The coin, a graveyard (ADR 0163), or a row that answers the question asked.
    POINTER(Cursor.POINTER),
    /// A hand card that can be played: it can be picked up.
    GRAB(Cursor.GRAB),
    /// A card held, picked up by a click or dragged.
    GRABBING(Cursor.GRABBING),
    /// A card on the table that a click chooses.
    CROSSHAIR(Cursor.CROSSHAIR),
    /// The board is playing out what happened: a press waits.
    PROGRESS(Cursor.PROGRESS);

    private final Cursor shape;

    BoardCursor(Cursor shape) {
        this.shape = shape;
    }

    /// What the pointer is over and what is going on.
    ///
    /// @param busy       the board plays out a change
    /// @param holding    a card is held
    /// @param onCoin     the pointer is on the coin, the turn button, or on a graveyard, which a click
    ///                   opens (ADR 0163)
    /// @param onRow      it is on a row that answers the question asked
    /// @param onPlayable it is on a hand card that can be played
    /// @param onTarget   it is on a card on the table that a click chooses
    public record Pointer(boolean busy, boolean holding, boolean onCoin, boolean onRow, boolean onPlayable,
                          boolean onTarget) {
    }

    /// The shape for `pointer`: a held card first, then the board at work, then what a press would do.
    public static BoardCursor of(Pointer pointer) {
        if (pointer.holding()) {
            return GRABBING;
        }
        if (pointer.busy()) {
            return PROGRESS;
        }
        if (pointer.onPlayable()) {
            return GRAB;
        }
        if (pointer.onTarget()) {
            return CROSSHAIR;
        }
        return pointer.onCoin() || pointer.onRow() ? POINTER : DEFAULT;
    }

    /// Goldberry's shape.
    public Cursor shape() {
        return shape;
    }

    /// The stage's class: `cursor-grab`.
    public String className() {
        return "cursor-" + name().toLowerCase(Locale.ROOT);
    }
}
