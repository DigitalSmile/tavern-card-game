package io.github.digitalsmile.tavern.net.server.clock;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/// The time a host lives on (ADR 0209): when it is, and when the tasks it puts off are due. The game's hosts
/// run on [#system()]. A test moves a clock of its own, so a deadline passes when the test says, not when a
/// busy machine gets round to it.
public interface HostClock extends InstantSource {

    /// Calls `task` once `delay` has passed, on a thread of the clock's; the task must only hand work to its host.
    Delay schedule(Duration delay, Runnable task);

    /// The system's clock, its tasks called on one daemon thread that every host shares.
    static HostClock system() {
        return SystemClock.INSTANCE;
    }

    /// [#system()].
    enum SystemClock implements HostClock {
        INSTANCE;

        private final ScheduledThreadPoolExecutor timers = timers();

        private static ScheduledThreadPoolExecutor timers() {
            var executor = new ScheduledThreadPoolExecutor(1, Thread.ofPlatform().daemon().name("host-clock").factory());
            executor.setRemoveOnCancelPolicy(true);
            return executor;
        }

        @Override
        public Instant instant() {
            return Instant.now();
        }

        @Override
        public Delay schedule(Duration delay, Runnable task) {
            var future = timers.schedule(task, Math.max(0, delay.toNanos()), TimeUnit.NANOSECONDS);
            return () -> future.cancel(false);
        }
    }
}
