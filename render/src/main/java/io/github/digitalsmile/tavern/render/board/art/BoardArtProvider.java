package io.github.digitalsmile.tavern.render.board.art;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/// Where the renderer gets the boards' pictures (ADR 0117), as it gets the cards' faces from a
/// `FaceProvider`: asked on the UI thread every frame until a board is on the GPU, so [#take] must
/// not block; the pictures are decoded elsewhere.
public interface BoardArtProvider {

    /// No art at all: every table is the blockout.
    BoardArtProvider NONE = new BoardArtProvider() {
        @Override
        public Optional<BoardPictures> take(BoardKey key) {
            return Optional.empty();
        }

        @Override
        public void prefetch(TableBoards table) {
        }

        @Override
        public boolean has(BoardKey key) {
            return false;
        }
    };

    /// The pictures of `key` when they are decoded; empty while they are not, or when there are none.
    /// Asking starts the decoding.
    Optional<BoardPictures> take(BoardKey key);

    /// Starts decoding the boards of `table` that are neither decoded nor being decoded.
    void prefetch(TableBoards table);

    /// Whether `key` has pictures to decode at all.
    boolean has(BoardKey key);

    /// The table objects' pictures (ADR 0119), one per [TablePicture] in its order, each
    /// [TablePicture#SIZE] square, when they are decoded; empty while they are not, or when there are
    /// none. Asking starts the decoding. None by default.
    default Optional<List<BoardPicture>> table() {
        return Optional.empty();
    }

    /// Starts decoding `key`'s pictures, as [#take] would, for the loading screen (ADR 0134): the
    /// future is done once they are decoded or could not be. Done at once by default.
    default CompletableFuture<?> fetch(BoardKey key) {
        return CompletableFuture.completedFuture(null);
    }

    /// Starts decoding the table objects' pictures, as [#table] would; done once they are decoded or
    /// could not be. Done at once by default.
    default CompletableFuture<?> fetchTable() {
        return CompletableFuture.completedFuture(null);
    }
}
