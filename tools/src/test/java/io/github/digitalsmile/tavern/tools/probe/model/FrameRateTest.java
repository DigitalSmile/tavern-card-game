package io.github.digitalsmile.tavern.tools.probe.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FrameRateTest {

    @Test
    void namesAndLabels() {
        assertEquals("60/1", new FrameRate(60, 1).toString());
        assertEquals("60 fps", new FrameRate(60, 1).label());
        assertEquals("29.97 fps", new FrameRate(30_000, 1_001).label());
        assertEquals(59.94, new FrameRate(60_000, 1_001).perSecond(), 0.001);
    }

    @Test
    void anUnknownRateIsNoFrameRate() {
        assertThrows(IllegalArgumentException.class, () -> new FrameRate(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new FrameRate(60, 0));
    }
}
