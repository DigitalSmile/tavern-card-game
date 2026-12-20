package io.github.digitalsmile.tavern.audio.cue;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BusTest {

    @Test
    void keysRoundTrip() {
        for (var bus : Bus.values()) {
            assertEquals(bus, Bus.of(bus.key()));
        }
        assertEquals("ambience", Bus.AMBIENCE.key());
        assertThrows(IllegalArgumentException.class, () -> Bus.of("master"));
    }
}
