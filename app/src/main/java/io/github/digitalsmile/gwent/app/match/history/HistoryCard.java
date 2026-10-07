package io.github.digitalsmile.gwent.app.match.history;

import io.github.digitalsmile.gwent.app.match.pick.PickCard;
import io.github.digitalsmile.gwent.app.match.view.TableSide;

import java.util.Objects;

/// A thumbnail of the history strip (ADR 0058): the card as printed, and whose it was.
public record HistoryCard(PickCard card, TableSide seat) {

    public HistoryCard {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(seat, "seat");
    }
}
