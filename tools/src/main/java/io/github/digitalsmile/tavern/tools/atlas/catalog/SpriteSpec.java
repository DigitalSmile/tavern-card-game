package io.github.digitalsmile.tavern.tools.atlas.catalog;

import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.Layer;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/// One sprite the catalogue expects in the dump.
///
/// @param key        name in the manifest, dot-separated (`border.gold`, `power.12`)
/// @param atlas      the atlas it goes into
/// @param layer      the face layer it is drawn on; empty for a card back or an icon
/// @param cardSpace  whether the source is a whole-card picture, so the sprite has a place on the
///                   card (every face layer and card back); icons have none
/// @param candidates files below the dump root, best first: the first one present is used (a
///                   layer that the card database lacks at the largest size comes from a smaller one)
public record SpriteSpec(String key, AtlasKind atlas, Optional<Layer> layer, boolean cardSpace,
                         List<Path> candidates) {

    public SpriteSpec {
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException(key + " has no source");
        }
        if (layer.isPresent() && !cardSpace) {
            throw new IllegalArgumentException(key + ": a face layer is in card space");
        }
        candidates = List.copyOf(candidates);
    }

    /// A face layer: a whole-card picture, transparent outside the part it draws.
    public static SpriteSpec layer(String key, AtlasKind atlas, Layer layer, Path... candidates) {
        return new SpriteSpec(key, atlas, Optional.of(layer), true, List.of(candidates));
    }

    /// A card back, stretched over the whole card.
    public static SpriteSpec back(String key, Path source) {
        return new SpriteSpec(key, AtlasKind.BACKS, Optional.empty(), true, List.of(source));
    }

    /// An icon outside the card.
    public static SpriteSpec icon(String key, Path source) {
        return new SpriteSpec(key, AtlasKind.ICONS, Optional.empty(), false, List.of(source));
    }
}
