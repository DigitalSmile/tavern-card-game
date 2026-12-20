package io.github.digitalsmile.tavern.tools.premium.manifest;

import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;

import java.time.Duration;
import java.util.Optional;

/// One baked stream as checked after the encode.
///
/// @param file     file name in the output directory
/// @param bytes    file size
/// @param codec    video codec as probed
/// @param duration container duration
/// @param audio    whether it has an audio track
/// @param poster   its first frame as a JPEG, relative to the output directory (ADR 0037)
public record BakedStream(StreamProfile profile, String file, long bytes, String codec, int width, int height,
                          Duration duration, boolean audio, Optional<String> poster) {

    /// A stream without a poster yet.
    public BakedStream(StreamProfile profile, String file, long bytes, String codec, int width, int height,
                       Duration duration, boolean audio) {
        this(profile, file, bytes, codec, width, height, duration, audio, Optional.empty());
    }

    /// This stream with its poster.
    public BakedStream withPoster(String posterFile) {
        return new BakedStream(profile, file, bytes, codec, width, height, duration, audio, Optional.of(posterFile));
    }
}
