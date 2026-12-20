package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.card.CardLook;

import java.util.Objects;

/// A pile as the scene draws it (ADR 0046): a stack of [BoardLayout#layers] cards, all of `look`
/// (a deck's back, a graveyard's top card).
///
/// @param count how many cards the pile holds
/// @param look  how its cards are drawn
public record PileStack(int count, CardLook look) {

    public PileStack {
        if (count < 0) {
            throw new IllegalArgumentException("a pile of " + count + " cards");
        }
        Objects.requireNonNull(look, "look");
    }

    /// How many layers the stack shows.
    public int layers() {
        return BoardLayout.layers(count);
    }
}
