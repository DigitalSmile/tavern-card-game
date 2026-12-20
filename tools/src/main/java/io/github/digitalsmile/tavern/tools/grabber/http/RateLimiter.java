package io.github.digitalsmile.tavern.tools.grabber.http;

import java.time.Duration;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.LongSupplier;

/// Spaces request starts at least `interval` apart across all threads.
///
/// Uses a lock instead of `synchronized` so waiting virtual threads never pin their carrier.
public final class RateLimiter {

    private final long intervalNanos;
    private final LongSupplier clock;
    private final Sleeper sleeper;
    private final ReentrantLock lock = new ReentrantLock();
    private long nextSlot;

    public RateLimiter(Duration interval) {
        this(interval, System::nanoTime, nanos -> Thread.sleep(Duration.ofNanos(nanos)));
    }

    RateLimiter(Duration interval, LongSupplier clock, Sleeper sleeper) {
        this.intervalNanos = interval.toNanos();
        this.clock = clock;
        this.sleeper = sleeper;
        this.nextSlot = clock.getAsLong();
    }

    /// Blocks until this caller may start a request.
    public void acquire() throws InterruptedException {
        if (intervalNanos <= 0) {
            return;
        }
        long wait;
        lock.lock();
        try {
            var now = clock.getAsLong();
            var slot = Math.max(now, nextSlot);
            nextSlot = slot + intervalNanos;
            wait = slot - now;
        } finally {
            lock.unlock();
        }
        if (wait > 0) {
            sleeper.sleep(wait);
        }
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(long nanos) throws InterruptedException;
    }
}
