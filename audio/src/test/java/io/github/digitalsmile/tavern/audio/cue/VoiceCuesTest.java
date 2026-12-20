package io.github.digitalsmile.tavern.audio.cue;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VoiceCuesTest {

    @Test
    void idsCarryLineAndLocale() {
        var id = VoiceCues.id("CIRI_CIRILLA_01040512", "en");
        assertEquals("voice.CIRI_CIRILLA_01040512.en", id);
        assertEquals(Optional.of(new VoiceCues.Line("CIRI_CIRILLA_01040512", "en")), VoiceCues.parse(id));
    }

    @Test
    void otherIdsAreNotVoice() {
        assertEquals(Optional.empty(), VoiceCues.parse("card.hover"));
        assertEquals(Optional.empty(), VoiceCues.parse("voice.ru"));
        assertEquals(Optional.empty(), VoiceCues.parse("voice.LINE."));
    }
}
