package io.github.digitalsmile.tavern.render.board.art;

import java.util.Objects;
import java.util.stream.Stream;

/// The boards a match is drawn on (design system 2.4): `near` is the player's half, `far` the
/// opponent's, turned 180° and joined at the centre line.
public record TableBoards(BoardKey near, BoardKey far) {

    public TableBoards {
        Objects.requireNonNull(near, "near");
        Objects.requireNonNull(far, "far");
    }

    /// A venue, or one faction against itself: the same board on both halves.
    public static TableBoards both(BoardKey board) {
        return new TableBoards(board, board);
    }

    /// The boards, near first, each once.
    public Stream<BoardKey> distinct() {
        return Stream.of(near, far).distinct();
    }
}
