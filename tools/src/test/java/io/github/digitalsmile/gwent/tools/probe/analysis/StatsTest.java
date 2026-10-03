package io.github.digitalsmile.gwent.tools.probe.analysis;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatsTest {

    @Test
    void minLowerMedianMaxAndSum() {
        assertEquals(Optional.of(new Stats(4, 1, 2, 9, 15)), Stats.of(List.of(9L, 1L, 3L, 2L)));
        assertEquals(Optional.of(new Stats(3, 1, 3, 9, 13)), Stats.of(List.of(9L, 1L, 3L)));
    }

    @Test
    void emptyHasNoStats() {
        assertEquals(Optional.empty(), Stats.of(List.of()));
    }
}
