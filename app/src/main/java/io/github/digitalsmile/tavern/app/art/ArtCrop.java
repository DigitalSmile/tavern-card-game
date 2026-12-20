package io.github.digitalsmile.tavern.app.art;

import dev.goldberry.render.model.PhysicalRect;

/// The parts of a card's art the menus show (ADR 0189), as shares of the art's width and height, and the
/// size the part is scaled to: a card's art is a tall picture whose subject stands in its upper half.
///
/// @param left   the part's left edge, a share of the art's width
/// @param top    its top edge, a share of the art's height
/// @param width  its width, a share of the art's width
/// @param height its height, a share of the art's height
/// @param scaledWidth  the width it is scaled to, in pixels
/// @param scaledHeight the height it is scaled to
public record ArtCrop(double left, double top, double width, double height, int scaledWidth, int scaledHeight) {

    /// A wide band across the subject: a deck's card in the builder's list.
    public static final ArtCrop STRIP = new ArtCrop(0, 0.2, 1, 0.22, 440, 140);
    /// A broad band from the top: a leader's banner, a deck in a carousel.
    public static final ArtCrop BANNER = new ArtCrop(0, 0.08, 1, 0.5, 520, 370);
    /// The upper part, tall: a deck's tile in the deck library, a leader to choose.
    public static final ArtCrop TILE = new ArtCrop(0, 0, 1, 0.82, 300, 420);

    public ArtCrop {
        if (left < 0 || top < 0 || width <= 0 || height <= 0 || left + width > 1 || top + height > 1) {
            throw new IllegalArgumentException("a crop lies inside the art: " + left + ", " + top + ", " + width
                    + ", " + height);
        }
        if (scaledWidth <= 0 || scaledHeight <= 0) {
            throw new IllegalArgumentException("a crop is scaled to a size: " + scaledWidth + " × " + scaledHeight);
        }
    }

    /// The part of an art of `artWidth` × `artHeight` pixels, at least one pixel each way.
    public PhysicalRect in(int artWidth, int artHeight) {
        int x = (int) Math.round(left * artWidth);
        int y = (int) Math.round(top * artHeight);
        int w = Math.clamp(Math.round(width * artWidth), 1, artWidth - x);
        int h = Math.clamp(Math.round(height * artHeight), 1, artHeight - y);
        return new PhysicalRect(x, y, w, h);
    }

    /// The word the image cache keys this crop by.
    public String key() {
        return left + "," + top + "," + width + "," + height + "@" + scaledWidth + "x" + scaledHeight;
    }
}
