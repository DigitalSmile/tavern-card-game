package io.github.digitalsmile.gwent.tools.probe.model;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

/// The video track of a probed file, as far as the container says without decoding.
///
/// @param codec          FFmpeg's codec name (`h264`, `vp9`)
/// @param builtInDecoder whether Goldberry's bundled FFmpeg decodes it; when false the asset
///                       baker has to transcode the file (a system decoder provider might still
///                       play it, but the game does not rely on one)
/// @param width          coded width in pixels
/// @param height         coded height in pixels
/// @param pixelFormat    FFmpeg's pixel format name (`yuv420p`), when known
/// @param bitRate        bits per second, when the container records it
/// @param duration       the track's own duration, when the container records it
/// @param frameRate      the stream's average frame rate, when known
/// @param frameCount     frames in the track, when the container records it (MP4 does, WebM
///                       doesn't)
public record VideoFacts(
        String codec,
        boolean builtInDecoder,
        int width,
        int height,
        Optional<String> pixelFormat,
        OptionalLong bitRate,
        Optional<Duration> duration,
        Optional<FrameRate> frameRate,
        OptionalLong frameCount) {

    public VideoFacts {
        Objects.requireNonNull(codec, "codec");
        Objects.requireNonNull(pixelFormat, "pixelFormat");
        Objects.requireNonNull(bitRate, "bitRate");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(frameRate, "frameRate");
        Objects.requireNonNull(frameCount, "frameCount");
    }

    /// Codec, size and pixel format: what every premium loop is expected to share.
    public String format() {
        return codec + " " + width + "×" + height + pixelFormat.map(p -> " " + p).orElse("");
    }
}
