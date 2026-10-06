package io.github.digitalsmile.gwent.tools.atlas.manifest;

import io.github.digitalsmile.gwent.tools.geom.Rect;

import java.util.Optional;

/// One piece of a baked sprite: where its pixels are and where they go on the card.
///
/// @param page page of the sprite's atlas
/// @param rect its pixels on the page, without the gutter
/// @param card its place in card space (992 × 1424); empty for an icon. It can differ in size from
///             `rect`: a layer taken from a smaller source is stretched
public record BakedPiece(int page, Rect rect, Optional<Rect> card) {
}
