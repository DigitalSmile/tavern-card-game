package io.github.digitalsmile.tavern.tools.palette.color;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeltaETest {

    /// Test pairs from Sharma, Wu and Dalal, "The CIEDE2000 color-difference formula" (2005), table 1.
    @ParameterizedTest
    @CsvSource({
            "50.0000, 2.6772, -79.7751, 50.0000, 0.0000, -82.7485, 2.0425",
            "50.0000, 3.1571, -77.2803, 50.0000, 0.0000, -82.7485, 2.8615",
            "50.0000, 2.8361, -74.0200, 50.0000, 0.0000, -82.7485, 3.4412",
            "50.0000, 0.0000, 0.0000, 50.0000, -1.0000, 2.0000, 2.3669",
            "50.0000, 2.5000, 0.0000, 73.0000, 25.0000, -18.0000, 27.1492",
            "60.2574, -34.0099, 36.2677, 60.4626, -34.1751, 39.4387, 1.2644",
    })
    void matchesThePublishedPairs(double l1, double a1, double b1, double l2, double a2, double b2, double expected) {
        var first = new Lab(l1, a1, b1);
        var second = new Lab(l2, a2, b2);
        assertEquals(expected, DeltaE.ciede2000(first, second), 1e-4);
        assertEquals(expected, DeltaE.ciede2000(second, first), 1e-4, "symmetric");
    }

    @Test
    void zeroForTheSameColourAndLargeForOpposites() {
        assertEquals(0, DeltaE.ciede2000(0xAF965A, 0xAF965A), 1e-12);
        assertTrue(DeltaE.ciede2000(0x000000, 0xFFFFFF) > 99);
        assertTrue(DeltaE.ciede2000(0xAF965A, 0xB0965A) < 1, "one step of red is not noticeable");
    }
}
