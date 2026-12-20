package io.github.digitalsmile.tavern.audio.cue;

import java.util.Locale;

/// The buses below `Master` of the design's mixer (design system 8.1), as the cue map names them.
/// The design gives each its own volume and ducks music under stingers and voice; no mixer exists.
public enum Bus {
    MUSIC,
    AMBIENCE,
    SFX,
    UI,
    VOICE;

    /// Name in the cue map.
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Bus of(String key) {
        for (var bus : values()) {
            if (bus.key().equals(key)) {
                return bus;
            }
        }
        throw new IllegalArgumentException("no bus '" + key + "'");
    }
}
