package io.github.digitalsmile.gwent.tools.atlas.bake;

import io.github.digitalsmile.gwent.tools.atlas.catalog.SpriteSpec;
import io.github.digitalsmile.gwent.tools.atlas.image.Pixels;
import io.github.digitalsmile.gwent.tools.geom.Rect;

import java.util.List;
import java.util.Optional;

/// A catalogue sprite read from the dump, cut to its visible pixels.
///
/// @param pieces one piece, or the pieces around a transparent window
/// @param source the file it came from, below the dump root, with `/` separators
public record LoadedSprite(SpriteSpec spec, List<Piece> pieces, String source) {

    public LoadedSprite {
        pieces = List.copyOf(pieces);
    }

    /// Trimmed pixels, transparent ones already bled, and where they go in card space (empty for an icon).
    public record Piece(Pixels pixels, Optional<Rect> card) {
    }
}
