package io.github.digitalsmile.tavern.render.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The backdrops in turn (ADR 0130): each held, the next fading in over its last seconds, round and
/// round, zooming slowly without a jump as one takes over from the other.
class BackdropCycleTest {

    private static final double HOLD = BackdropCycle.HOLD;
    private static final double FADE = BackdropCycle.FADE;

    @Test
    void eachShowsInTurnAndTheNextFadesInAtTheEnd() {
        var start = BackdropCycle.at(0, 4);
        assertEquals(0, start.current());
        assertEquals(1, start.next());
        assertEquals(0, start.blend());
        assertEquals(0.5f, BackdropCycle.at(HOLD - FADE / 2, 4).blend(), 1e-5);
        var second = BackdropCycle.at(HOLD + 1, 4);
        assertEquals(1, second.current());
        assertEquals(0, second.blend());
        assertEquals(0, BackdropCycle.at(4 * HOLD + 1, 4).current(), "round again");
        assertEquals(3, BackdropCycle.at(3 * HOLD + 1, 4).current());
        assertEquals(0, BackdropCycle.at(3 * HOLD + 1, 4).next());
    }

    @Test
    void theZoomCarriesOnAsTheNextTakesOverAndTheDriftAlternates() {
        double justBefore = HOLD - 1e-6;
        var fading = BackdropCycle.at(justBefore, 3);
        var taken = BackdropCycle.at(HOLD, 3);
        assertEquals(fading.nextZoom(), taken.zoom(), 1e-4, "no jump");
        assertTrue(fading.zoom() > taken.zoom(), "the one going has zoomed further");
        assertTrue(taken.zoom() > 1 && taken.zoom() < 1 + BackdropCycle.ZOOM);
        assertEquals(-fading.side(), taken.side(), "the other way");
    }

    @Test
    void oneBackdropNeverFadesAndTheFirstComesOutOfBlack() {
        var alone = BackdropCycle.at(HOLD - 0.5, 1);
        assertEquals(0, alone.current());
        assertEquals(0, alone.blend());
        assertEquals(0, BackdropCycle.at(0, 2).intro());
        assertEquals(1, BackdropCycle.at(BackdropCycle.INTRO, 2).intro());
        assertThrows(IllegalArgumentException.class, () -> BackdropCycle.at(0, 0));
    }
}
