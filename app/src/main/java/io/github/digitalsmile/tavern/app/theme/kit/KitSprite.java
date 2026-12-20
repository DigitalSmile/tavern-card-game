package io.github.digitalsmile.tavern.app.theme.kit;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/// One sprite of the owner's UI kit (ADR 0127), as the art set's manifest lists it under `ui`.
///
/// @param key    its name in the manifest: `button-normal`, `panel-ornate`
/// @param file   the picture
/// @param width  its width in the picture's pixels
/// @param height its height in the picture's pixels
/// @param scale  the density it was drawn at: its pixels over layout pixels
/// @param slice  where it is cut in nine, in the picture's pixels; empty for a piece drawn whole
public record KitSprite(String key, Path file, int width, int height, double scale, Optional<Insets> slice) {

    /// A nine-slice's insets, in the picture's pixels, in the manifest's order.
    public record Insets(int left, int top, int right, int bottom) {

        public Insets {
            if (left < 0 || top < 0 || right < 0 || bottom < 0) {
                throw new IllegalArgumentException("negative insets " + left + " " + top + " " + right + " " + bottom);
            }
        }
    }

    public KitSprite {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(slice, "slice");
        if (!(scale > 0) || width <= 0 || height <= 0) {
            throw new IllegalArgumentException(key + ": " + width + " × " + height + " at " + scale);
        }
        slice.ifPresent(insets -> {
            if (insets.left() + insets.right() >= width || insets.top() + insets.bottom() >= height) {
                throw new IllegalArgumentException(key + ": insets " + insets + " do not fit " + width + " × " + height);
            }
        });
    }
}
