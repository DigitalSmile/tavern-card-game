package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.net.fixture.ManualClock;
import io.github.digitalsmile.tavern.net.server.clock.Delay;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The host's timers on a clock the test moves (ADR 0209).
class HostThreadTest {

    private final ManualClock clock = new ManualClock();
    private final List<String> ran = new CopyOnWriteArrayList<>();

    /// Waits until everything posted to `thread` before now has run.
    private static void drain(HostThread thread) throws InterruptedException {
        var done = new CountDownLatch(1);
        thread.post(done::countDown);
        assertTrue(done.await(10, TimeUnit.SECONDS));
    }

    @Test
    void aTimerRunsOnItsThreadWhenTheClockPassesItsTime() throws InterruptedException {
        try (var thread = new HostThread("test", e -> ran.add("broke: " + e), clock)) {
            thread.later(Duration.ofSeconds(2), () -> ran.add("two"));
            thread.later(Duration.ofSeconds(1), () -> ran.add("one"));
            clock.advance(Duration.ofMillis(999));
            drain(thread);
            assertEquals(List.of(), ran, "not yet");

            clock.advance(Duration.ofSeconds(1));
            drain(thread);

            assertEquals(List.of("one"), ran);
            clock.advance(Duration.ofSeconds(1));
            drain(thread);
            assertEquals(List.of("one", "two"), ran);
        }
    }

    @Test
    void aCancelledTimerNeverRunsEvenOnceDue() throws InterruptedException {
        try (var thread = new HostThread("test", e -> ran.add("broke: " + e), clock)) {
            var gate = new CountDownLatch(1);
            var timer = new AtomicReference<Delay>();
            // the thread is busy while the timer falls due, so its run waits in the queue behind the task that
            // cancels it
            thread.post(() -> {
                try {
                    gate.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                timer.get().cancel();
            });
            timer.set(thread.later(Duration.ofSeconds(1), () -> ran.add("late")));
            clock.advance(Duration.ofSeconds(1));
            gate.countDown();
            drain(thread);

            assertEquals(List.of(), ran);
        }
    }

    @Test
    void aClosedThreadRunsNoTimer() throws InterruptedException {
        var thread = new HostThread("test", e -> ran.add("broke: " + e), clock);
        thread.later(Duration.ofSeconds(1), () -> ran.add("after close"));
        thread.close();
        clock.advance(Duration.ofSeconds(2));

        assertEquals(0, clock.waiting());
        assertEquals(List.of(), ran);
    }
}
