package io.github.digitalsmile.gwent.app.card.face;

import dev.goldberry.image.Image;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.render.face.FaceProvider;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Consumer;

/// The game's [FaceProvider] (ADR 0049): faces the renderer asks for, and faces the match will need
/// soon, made ahead.
public interface CardFaces extends FaceProvider {

    /// No faces at all: every card procedural, names included.
    CardFaces NONE = new CardFaces() {
        @Override
        public Optional<FaceImage> take(long key) {
            return Optional.empty();
        }

        @Override
        public void prefetch(Collection<Long> keys) {
        }

        @Override
        public boolean hasArtwork() {
            return false;
        }

        @Override
        public void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
            onUi.accept(Optional.empty());
        }
    };

    /// Starts making the faces of `keys` that are neither made nor being made.
    void prefetch(Collection<Long> keys);

    /// Whether the art and the frame set were found, so [CardStyle#ARTWORK] shows them.
    boolean hasArtwork();

    /// The artwork front of `cardId` with `marks`, its numbers now (ADR 0055), at the inspect view's
    /// size ([#PORTRAIT_WIDTH] × [#PORTRAIT_HEIGHT], ADR 0050), handed to `onUi` on the UI thread;
    /// empty without the art.
    void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi);

    /// The portrait of `cardId` without its art (ADR 0073): what the inspect view lays over a premium
    /// card's video; handed to `onUi` on the UI thread, empty without the frame set. None by default.
    default void portraitOverlay(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
        onUi.accept(Optional.empty());
    }

    /// The inspect view's face: twice the face cache's.
    int PORTRAIT_WIDTH = 2 * FaceImage.WIDTH;
    int PORTRAIT_HEIGHT = 2 * FaceImage.HEIGHT;
}
