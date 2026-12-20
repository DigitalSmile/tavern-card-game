package io.github.digitalsmile.tavern.faces.premium;

import java.util.Objects;
import java.util.Optional;

/// One baked stream of a premium card (ADR 0016): its file and size, and its poster, the first frame
/// as a still (ADR 0037). Paths are relative to the bake's directory, as the manifest stores them.
///
/// @param file   the WebM stream
/// @param width  pixels across
/// @param height pixels down
/// @param audio  whether it carries sound (the inspect stream does)
/// @param poster the still, if the bake wrote one
public record PremiumStream(String file, int width, int height, boolean audio, Optional<String> poster) {

    public PremiumStream {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(poster, "poster");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("a stream of " + width + "×" + height);
        }
    }
}
