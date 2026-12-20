package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.render.card.CardLook;

import java.util.Objects;

/// A deck or graveyard as the view shows it (ADR 0046): how many cards it holds and the look of
/// the card on top (a deck's back, a graveyard's last card).
public record PileView(int count, CardLook top) {

    public static final PileView EMPTY = new PileView(0, MatchProjection.HIDDEN);

    public PileView {
        if (count < 0) {
            throw new IllegalArgumentException("a pile of " + count + " cards");
        }
        Objects.requireNonNull(top, "top");
    }

    /// The same top with `value` cards.
    public PileView withCount(int value) {
        return new PileView(value, top);
    }
}
