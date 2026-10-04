package io.github.digitalsmile.gwent.tools.premium.manifest;

import io.github.digitalsmile.gwent.tools.premium.encode.StreamProfile;

import java.time.Duration;

/// One baked stream as checked after the encode.
///
/// @param file     file name in the output directory
/// @param bytes    file size
/// @param codec    video codec as probed
/// @param duration container duration
/// @param audio    whether it has an audio track
public record BakedStream(StreamProfile profile, String file, long bytes, String codec, int width, int height,
                          Duration duration, boolean audio) {
}
