package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.board.Lane;

import java.util.Objects;

/// An empty slot opened in a lane: where a dragged card would land (ADR 0045). The lane's cards
/// from `index` on move one slot to the right.
public record Gap(Lane lane, int index) {

    public Gap {
        Objects.requireNonNull(lane, "lane");
        if (index < 0) {
            throw new IllegalArgumentException("slot " + index);
        }
    }
}
