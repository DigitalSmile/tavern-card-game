package io.github.digitalsmile.gwent.tools.probe.model;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/// What a probe learned about one media file.
///
/// @param file     the probed file
/// @param bytes    its size on disk
/// @param duration the whole presentation's length, when the container says
/// @param video    the default video track, if any
/// @param audio    the default audio track, if any
public record MediaFacts(
        Path file, long bytes, Optional<Duration> duration, Optional<VideoFacts> video, Optional<AudioFacts> audio) {

    public MediaFacts {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(video, "video");
        Objects.requireNonNull(audio, "audio");
        if (bytes < 0) {
            throw new IllegalArgumentException("negative size " + bytes);
        }
    }

    /// Whether every track present is decoded by Goldberry's bundled FFmpeg; when not, the file
    /// needs a transcode to royalty-free codecs before the game can play it.
    public boolean playableAsIs() {
        return video.map(VideoFacts::builtInDecoder).orElse(true) && audio.map(AudioFacts::builtInDecoder).orElse(true);
    }
}
