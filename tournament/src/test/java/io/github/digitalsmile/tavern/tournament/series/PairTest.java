package io.github.digitalsmile.tavern.tournament.series;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PairTest {

    @Test
    void aPairHoldsAsValueThenBs() {
        var pair = Pair.of(side -> side == Side.A ? "first" : "second");
        assertEquals(new Pair<>("first", "second"), pair);
        assertEquals("first", pair.get(Side.A));
        assertEquals("second", pair.get(Side.B));
        assertEquals(new Pair<>(0, 1), Pair.of(Side::ordinal));
    }

    @Test
    void aPairHoldsNoNull() {
        assertThrows(NullPointerException.class, () -> new Pair<>("a", null));
        assertThrows(NullPointerException.class, () -> Pair.of(side -> side == Side.A ? "a" : null));
    }
}
