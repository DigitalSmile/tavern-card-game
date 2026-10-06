package io.github.digitalsmile.gwent.audio.cue;

import java.util.Locale;

/// The mixer's buses below `Master` (design system 8.1). Each has its own volume setting; music
/// ducks under stingers and voice.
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
