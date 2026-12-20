package io.github.digitalsmile.tavern.render.board.art;

import java.nio.file.Path;
import java.util.Objects;

/// One board's prepared pictures (board-art.md 3): the ground plate and its normal map, laid on the
/// table by [GroundMapping], and the frame material and its normal map, wrapped around the rail.
///
/// @param key         which board
/// @param ground      the plate, 2752 × 1536, lanes on the rows
/// @param groundNormal its normal map, at half size
/// @param frame       the rail's material, tiling in x and y
/// @param frameNormal its normal map
/// @param frameTile   world units one tile of the material spans (`boards[].frame.tile_units`)
public record BoardArt(BoardKey key, Path ground, Path groundNormal, Path frame, Path frameNormal, float frameTile) {

    public BoardArt {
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
