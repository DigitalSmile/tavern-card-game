package io.github.digitalsmile.tavern.tools.premium.frames;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/// Decodes still pictures out of a video.
@FunctionalInterface
public interface FrameSource {

    /// The pictures shown at `times`, in order, as opaque RGB images.
    ///
    /// @throws IOException when the video cannot be opened or a picture does not arrive
    List<BufferedImage> frames(Path video, List<Duration> times) throws IOException;
}
