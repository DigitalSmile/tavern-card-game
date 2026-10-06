package io.github.digitalsmile.gwent.app.card.face;

import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.render.face.FaceProvider;

import java.util.Collection;
import java.util.Optional;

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
    };

    /// Starts making the faces of `keys` that are neither made nor being made.
    void prefetch(Collection<Long> keys);

    /// Whether the art and the frame set were found, so [CardStyle#ARTWORK] shows them.
    boolean hasArtwork();
}
