package io.github.digitalsmile.tavern.tools.palette.measure;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MeasurementTest {

    @Test
    void aFlatRegionHasItsColourAndNoSpread() {
        var m = Measurement.of(new int[]{0xAF965A, 0xAF965A, 0xAF965A});
        assertEquals(0xAF965A, m.median());
        assertEquals(0xAF965A, m.mean());
        assertEquals(3, m.pixels());
        assertEquals(0, m.spread(), 1e-12);
    }

    @Test
    void theMedianIgnoresAFewStrayPixels() {
        var m = Measurement.of(new int[]{0x102030, 0x102030, 0x102030, 0x102030, 0xFFFFFF});
        assertEquals(0x102030, m.median());
        assertEquals(0x404D59, m.mean(), "the mean is pulled towards the stray white");
        assertTrue(m.spread() > 10, "the stray pixel shows as spread");
    }

    @Test
    void channelsAreMedianedApartAndAlphaIgnored() {
        var m = Measurement.of(new int[]{0xFF100000, 0x00003000, 0x7F000050});
        assertEquals(0x000000, m.median(), "each channel's median of {0x10,0,0}, {0,0x30,0}, {0,0,0x50}");
        assertThrows(IllegalArgumentException.class, () -> Measurement.of(new int[0]));
    }
}
