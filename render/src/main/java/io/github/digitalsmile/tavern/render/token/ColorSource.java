package io.github.digitalsmile.tavern.render.token;

/// Where a colour token's value comes from (design system 0).
public enum ColorSource {
    /// Measured: pixel-sampled from a reference picture.
    MEASURED("M"),
    /// Estimated: a starting point from observation, to be measured.
    ESTIMATED("E");

    private final String code;

    ColorSource(String code) {
        this.code = code;
    }

    /// The one-letter code of the token files and the design system's tables.
    public String code() {
        return code;
    }

    public static ColorSource of(String code) {
        for (var source : values()) {
            if (source.code.equals(code)) {
                return source;
            }
        }
        throw new IllegalArgumentException("no colour source '" + code + "'");
    }
}
