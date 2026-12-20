package io.github.digitalsmile.tavern.net.fixture;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManualClockTest {

    private static final Instant START = Instant.parse("2026-10-18T12:00:00Z");

    @Test
    void tasksRunInTheOrderTheyFallDueAtTheirOwnTime() {
        var clock = new ManualClock(START);
        var seen = new ArrayList<String>();
        clock.schedule(Duration.ofSeconds(3), () -> seen.add("c at " + clock.instant()));
        clock.schedule(Duration.ofSeconds(1), () -> seen.add("a at " + clock.instant()));
        clock.schedule(Duration.ofSeconds(1), () -> seen.add("b at " + clock.instant()));
        var cancelled = clock.schedule(Duration.ofSeconds(2), () -> seen.add("cancelled"));
        cancelled.cancel();

        clock.advance(Duration.ofSeconds(2));

        assertEquals(List.of("a at " + START.plusSeconds(1), "b at " + START.plusSeconds(1)), seen);
        assertEquals(START.plusSeconds(2), clock.instant());
        clock.next();
        assertEquals("c at " + START.plusSeconds(3), seen.getLast());
        assertEquals(0, clock.waiting());
    }

    @Test
    void aTaskScheduledByATaskRunsWhenItFallsDueInTheSameAdvance() {
        var clock = new ManualClock(START);
        var seen = new ArrayList<Instant>();
        clock.schedule(Duration.ofSeconds(1), () -> clock.schedule(Duration.ofSeconds(1), () -> seen.add(clock.instant())));

        clock.advance(Duration.ofSeconds(5));

        assertEquals(List.of(START.plusSeconds(2)), seen);
        assertEquals(START.plusSeconds(5), clock.instant());
    }

    @Test
    void awaitingATaskEndsWhenOneIsScheduledOrAfterTheTimeout() throws InterruptedException {
        var clock = new ManualClock(START);
        assertFalse(clock.awaitWaiting(Duration.ofMillis(10)));
        Thread.ofVirtual().start(() -> clock.schedule(Duration.ofSeconds(1), () -> {
        }));
        assertTrue(clock.awaitWaiting(Duration.ofSeconds(10)));
    }
}
