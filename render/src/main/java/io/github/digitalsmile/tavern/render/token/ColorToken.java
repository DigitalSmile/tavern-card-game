package io.github.digitalsmile.tavern.render.token;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/// One colour token (design system 1.1): an sRGB value, `#RRGGBB`. Shaders convert it to linear.
///
/// @param name   token name (`gold-300`, `frame-bronze-board`)
/// @param group  table group (`core`, `card-frame`, `faction`, …)
/// @param value  `#RRGGBB`, upper case
/// @param source measured or estimated
/// @param use    what it colours
/// @param sample where a measured value was sampled (picture and region), when the sampler set it
public record ColorToken(String name, String group, String value, ColorSource source, String use,
                         Optional<String> sample) {

    private static final Pattern HEX = Pattern.compile("#[0-9A-F]{6}");

    public ColorToken {
        value = value.toUpperCase(Locale.ROOT);
        if (!HEX.matcher(value).matches()) {
            throw new IllegalArgumentException(name + ": not #RRGGBB: " + value);
        }
    }

    /// The value as `0xRRGGBB`.
    public int rgb() {
        return Integer.parseInt(value.substring(1), 16);
    }

    /// `rgb` as `#RRGGBB`.
    public static String hex(int rgb) {
        return "#%06X".formatted(rgb & 0xFFFFFF);
    }

    /// This token with a measured value, sampled at `sample`.
    public ColorToken measured(int rgb, String sample) {
        return new ColorToken(name, group, hex(rgb), ColorSource.MEASURED, use, Optional.of(sample));
    }
}
