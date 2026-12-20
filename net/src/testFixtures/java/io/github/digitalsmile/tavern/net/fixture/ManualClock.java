package io.github.digitalsmile.tavern.net.fixture;

import io.github.digitalsmile.tavern.net.server.clock.Delay;
import io.github.digitalsmile.tavern.net.server.clock.HostClock;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.PriorityQueue;

/// A [HostClock] the test moves (ADR 0209): time passes only in [#advance] and [#next], which call the tasks
/// due, in the order they are due, on the test's thread. A host's task only posts to its thread, so the test
/// then waits on what the host sends, as it would for any message.
public final class ManualClock implements HostClock {

    private final PriorityQueue<Task> waiting = new PriorityQueue<>(
            Comparator.comparing(Task::at).thenComparingLong(Task::order));
    private Instant now;
    private long scheduled;

    /// A clock at `start`.
    public ManualClock(Instant start) {
        now = start;
    }

    /// A clock at the system's time now.
    public ManualClock() {
        this(Instant.now());
    }

    @Override
    public synchronized Instant instant() {
        return now;
    }

    @Override
    public synchronized Delay schedule(Duration delay, Runnable task) {
        var entry = new Task(now.plus(delay.isNegative() ? Duration.ZERO : delay), scheduled++, task);
        waiting.add(entry);
        notifyAll();
        return () -> {
            synchronized (this) {
                waiting.remove(entry);
            }
        };
    }

    /// Moves the time on by `by`, calling every task that falls due on the way.
    public void advance(Duration by) {
        Instant target;
        synchronized (this) {
            target = now.plus(by);
        }
        while (true) {
            Task due;
            synchronized (this) {
                var first = waiting.peek();
                if (first == null || first.at().isAfter(target)) {
                    now = target;
                    return;
                }
                due = waiting.poll();
                now = due.at();
            }
            due.task().run();
        }
    }

    /// Moves the time on to the first task waiting and calls it; nothing when none waits.
    public void next() {
        Duration gap;
        synchronized (this) {
            var first = waiting.peek();
            if (first == null) {
                return;
            }
            gap = Duration.between(now, first.at());
        }
        advance(gap);
    }

    /// Waits up to `timeout` of real time for a task to be scheduled; whether one waits.
    public synchronized boolean awaitWaiting(Duration timeout) throws InterruptedException {
        long end = System.nanoTime() + timeout.toNanos();
        while (waiting.isEmpty()) {
            long left = end - System.nanoTime();
            if (left <= 0) {
                return false;
            }
            wait(Math.max(1, left / 1_000_000));
        }
        return true;
    }

    /// How many tasks wait.
    public synchronized int waiting() {
        return waiting.size();
    }

    private record Task(Instant at, long order, Runnable task) {
    }
}
