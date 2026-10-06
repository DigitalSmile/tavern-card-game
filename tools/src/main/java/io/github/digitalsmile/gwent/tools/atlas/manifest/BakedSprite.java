package io.github.digitalsmile.gwent.tools.atlas.manifest;

import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;
import io.github.digitalsmile.gwent.tools.atlas.catalog.Layer;

import java.util.List;
import java.util.Optional;

/// A sprite as baked. Most sprites are one piece; a frame with a large transparent window (a card
/// border) is stored as the pieces around the window, which is not baked at all.
///
/// @param key    catalogue key (`border.gold`)
/// @param atlas  its atlas
/// @param pieces its pieces, drawn together
/// @param layer  face layer; empty for card backs and icons
/// @param source file below the dump root it came from
public record BakedSprite(String key, AtlasKind atlas, List<BakedPiece> pieces, Optional<Layer> layer,
                          String source) {

    public BakedSprite {
        if (pieces.isEmpty()) {
            throw new IllegalArgumentException(key + " has no piece");
        }
        pieces = List.copyOf(pieces);
    }
}
