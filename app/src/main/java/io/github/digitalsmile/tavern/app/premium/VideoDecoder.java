package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.picture.Picture;

import java.nio.file.Path;
import java.util.Optional;

/// One decoder of the [StreamPool] (ADR 0072): plays one stream at a time, looping, silent. Driven on
/// the UI thread; decoding happens on its own.
public interface VideoDecoder extends AutoCloseable {

    /// Plays `stream` from its start, looping, in place of what played.
    void open(Path stream);

    /// Stops decoding until the next [#open].
    void pause();

    /// The picture to show now; empty before the first is decoded.
    Optional<Picture> shown();

    /// Releases the decoder.
    @Override
    void close();
}
