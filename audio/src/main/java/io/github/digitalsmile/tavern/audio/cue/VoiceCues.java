package io.github.digitalsmile.tavern.audio.cue;

import java.util.Optional;

/// Voice line cues: `voice.<lineId>.<locale>`. They are not listed in the cue map one by one;
/// a card's lines and their files come from the grabbed card → lines table (design system 8).
public final class VoiceCues {

    public static final String PREFIX = "voice.";

    private VoiceCues() {
    }

    public static String id(String lineId, String locale) {
        return PREFIX + lineId + "." + locale;
    }

    /// The line id and locale of a voice cue id.
    public static Optional<Line> parse(String cueId) {
        if (!cueId.startsWith(PREFIX)) {
            return Optional.empty();
        }
        int dot = cueId.lastIndexOf('.');
        if (dot <= PREFIX.length() || dot == cueId.length() - 1) {
            return Optional.empty();
        }
        return Optional.of(new Line(cueId.substring(PREFIX.length(), dot), cueId.substring(dot + 1)));
    }

    /// A voice line in one locale.
    public record Line(String lineId, String locale) {
    }
}
