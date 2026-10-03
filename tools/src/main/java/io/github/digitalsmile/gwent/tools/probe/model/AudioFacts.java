package io.github.digitalsmile.gwent.tools.probe.model;

import java.util.Objects;
import java.util.OptionalLong;

/// The audio track of a probed file.
///
/// @param codec          FFmpeg's codec name (`aac`, `opus`)
/// @param builtInDecoder whether Goldberry's bundled FFmpeg decodes it
/// @param sampleRate     samples per second
/// @param channels       channel count
/// @param bitRate        bits per second, when the container records it
public record AudioFacts(String codec, boolean builtInDecoder, int sampleRate, int channels, OptionalLong bitRate) {

    public AudioFacts {
        Objects.requireNonNull(codec, "codec");
        Objects.requireNonNull(bitRate, "bitRate");
    }

    /// Codec, rate and channels: what every premium loop is expected to share.
    public String format() {
        return codec + " " + sampleRate + " Hz " + channels + " ch";
    }
}
