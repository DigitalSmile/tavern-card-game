package io.github.digitalsmile.gwent.tools.probe.analysis;

import io.github.digitalsmile.gwent.tools.probe.model.FrameRate;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/// What the probed set has in common: the yardstick outliers are measured against.
///
/// @param videoFormat    most common video format (`h264 568×820 yuv420p`), if any file has video
/// @param frameRate      most common video frame rate, if any file states one
/// @param audioFormat    most common audio format (`aac 44100 Hz 2 ch`), if most files have audio
/// @param medianDuration median container duration, if any file reports one
public record Reference(Optional<String> videoFormat, Optional<FrameRate> frameRate, Optional<String> audioFormat,
                        Optional<Duration> medianDuration) {

    public Reference {
        Objects.requireNonNull(videoFormat, "videoFormat");
        Objects.requireNonNull(frameRate, "frameRate");
        Objects.requireNonNull(audioFormat, "audioFormat");
        Objects.requireNonNull(medianDuration, "medianDuration");
    }
}
