package io.github.digitalsmile.tavern.tools.premium.encode;

import java.io.IOException;
import java.nio.file.Path;

/// Bakes one stream of a premium source.
@FunctionalInterface
public interface Encoder {

    /// Writes `target` completely or not at all.
    ///
    /// @throws IOException when the encode fails; the message says why
    void encode(Path source, StreamProfile profile, Path target) throws IOException;
}
