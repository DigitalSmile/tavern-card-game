package io.github.digitalsmile.gwent.app.match.input;

import io.github.digitalsmile.gwent.render.board.Lane;

/// What a click on the board hit.
public sealed interface Target {

    /// A card, by its scene key (its instance id).
    record OnCard(int key) implements Target {
    }

    /// The free surface of a row lane, where a card would go in at `index`.
    record OnLane(Lane lane, int index) implements Target {
    }

    /// Anything else: the surface off the rows, the sky.
    record Elsewhere() implements Target {
    }
}
