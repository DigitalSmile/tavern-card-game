package io.github.digitalsmile.tavern.tools.premium.encode;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StreamProfileTest {

    @Test
    void everyStreamHasTheArtsAspectAndEvenSides() {
        for (var profile : StreamProfile.values()) {
            double aspect = profile.width() / (double) profile.height();
            assertEquals(StreamProfile.ART_ASPECT, aspect, 0.005 * StreamProfile.ART_ASPECT, profile.name());
            assertEquals(0, profile.width() % 2, "4:2:0 chroma needs even sides");
            assertEquals(0, profile.height() % 2);
        }
    }

    @Test
    void theBoardIsSilentVp9AndTheInspectViewAv1WithSound() {
        assertEquals("vp9", StreamProfile.BOARD.codec());
        assertFalse(StreamProfile.BOARD.audio());
        assertEquals("av1", StreamProfile.INSPECT.codec());
        assertTrue(StreamProfile.INSPECT.audio());
        assertTrue(StreamProfile.INSPECT.height() > StreamProfile.BOARD.height());
    }

    @Test
    void filesAreNamedByCardAndStream() {
        assertEquals("112101-board.webm", StreamProfile.BOARD.fileName(112101));
        assertEquals("112101-inspect.webm", StreamProfile.INSPECT.fileName(112101));
    }
}
