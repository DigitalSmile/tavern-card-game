package io.github.digitalsmile.tavern.render.board.art;

import java.util.Objects;

/// One board's four pictures, decoded ([BoardArt]): what the renderer uploads for a half.
///
/// @param frameTile world units one tile of the frame material spans
public record BoardPictures(BoardKey key, BoardPicture ground, BoardPicture groundNormal, BoardPicture frame,
                            BoardPicture frameNormal, float frameTile) {

    public BoardPictures {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(ground, "ground");
        Objects.requireNonNull(groundNormal, "groundNormal");
        Objects.requireNonNull(frame, "frame");
        Objects.requireNonNull(frameNormal, "frameNormal");
        if (!(frameTile > 0)) {
            throw new IllegalArgumentException("a frame tile spans more than nothing: " + frameTile);
        }
    }
}
