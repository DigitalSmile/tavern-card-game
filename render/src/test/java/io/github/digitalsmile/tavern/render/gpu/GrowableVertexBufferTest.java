package io.github.digitalsmile.tavern.render.gpu;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The growth rule of a [GrowableVertexBuffer], without a GPU: the smallest power of two that holds
/// the count, at least the minimum (the cards' 64, the signs' 32, the ribbons' 256).
class GrowableVertexBufferTest {

    @ParameterizedTest
    @CsvSource({
            "0, 64, 64", "1, 64, 64", "64, 64, 64", "65, 64, 128", "128, 64, 128", "129, 64, 256",
            "1, 32, 32", "33, 32, 64", "100, 32, 128",
            "1, 256, 256", "256, 256, 256", "257, 256, 512", "1000, 256, 1024",
            "1, 1, 2", "2, 1, 2", "3, 1, 4"
    })
    void theCapacityIsTheSmallestPowerOfTwoThatHoldsTheCountAndAtLeastTheMinimum(int count, int minimum,
                                                                                  int capacity) {
        assertEquals(capacity, GrowableVertexBuffer.capacity(count, minimum));
    }

    /// The ribbons' rule had no floor of 1 under `count - 1`; for any count drawn (1 or more) it is
    /// the same.
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 255, 256, 257, 4095, 4096, 4097})
    void theRibbonsOwnRuleGivesTheSameRoom(int count) {
        int ribbons = Math.max(256, Integer.highestOneBit(count - 1) << 1);
        assertEquals(ribbons, GrowableVertexBuffer.capacity(count, 256));
        assertTrue(ribbons >= count);
    }
}
