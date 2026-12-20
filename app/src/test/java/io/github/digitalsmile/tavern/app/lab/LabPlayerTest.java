package io.github.digitalsmile.tavern.app.lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LabPlayerTest {

    @Test
    void theVirtualClockRunsAtTheRateAndStandsStillWhenPaused() {
        var player = new LabPlayer(100);
        assertEquals(0, player.now(100));
        assertEquals(2, player.now(102), 1e-9);
        player.rate(102, 0.25);
        assertEquals(2.5, player.now(104), 1e-9, "slow motion");
        player.pause(104);
        assertEquals(2.5, player.now(200), 1e-9, "paused");
        player.play(200);
        assertEquals(2.75, player.now(201), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> player.rate(201, 0));
    }

    @Test
    void anEffectRunsAlongItsTimelineAndLoopsOrStops() {
        var player = new LabPlayer(0);
        player.restart(0, 1.0);
        assertEquals(1.0 + LabPlayer.TAIL, player.length(), 1e-9);
        assertEquals(0.5, player.position(0.5), 1e-9);
        assertFalse(player.tick(1.0));
        assertTrue(player.tick(1.5), "past the end: again");
        assertEquals(0, player.position(1.5), 1e-9);
        player.loop(false);
        assertFalse(player.tick(3.0));
        assertFalse(player.playing(), "stopped at the end");
        assertEquals(player.length(), player.position(10), 1e-9);
        player.play(10);
        assertEquals(0, player.position(10), 1e-9, "playing an ended effect starts it again");
    }

    @Test
    void scrubbingPausesAtThePointAndStartsTheEffectThatFarBack() {
        var player = new LabPlayer(0);
        player.restart(5, 2.0);
        double before = player.now(6);
        player.scrub(6, 0.75);
        assertFalse(player.playing());
        assertEquals(0.75, player.position(50), 1e-9);
        assertEquals(before - 0.75, player.start(), 1e-9, "the clock never goes back; the start does");
        player.scrub(7, 99);
        assertEquals(player.length(), player.position(7), 1e-9, "clamped to the timeline");
    }
}
