package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.net.server.clock.Delay;
import io.github.digitalsmile.tavern.net.server.clock.HostClock;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

/// The one thread a host's state lives on (ADR 0197, ADR 0199): the connections and the timers only
/// post to it, so a match or a lobby is never touched by two threads. A task that throws hands its
/// exception to the owner's handler; once closed, nothing posted or scheduled runs.
///
/// Its timers run on a [HostClock] (ADR 0209), and each can be cancelled: cancelled on this thread, it never
/// runs, even when its time has come and it waits in the queue.
public final class HostThread implements AutoCloseable {

    private final ExecutorService executor;
    private final Consumer<RuntimeException> broke;
    private final HostClock clock;
    private final Set<Delay> pending = ConcurrentHashMap.newKeySet();

    /// A thread whose timers run on the system's clock.
    ///
    /// @param name  the thread's name
    /// @param broke what to do when a task throws
    public HostThread(String name, Consumer<RuntimeException> broke) {
        this(name, broke, HostClock.system());
    }

    /// @param name  the thread's name
    /// @param broke what to do when a task throws
    /// @param clock when the timers are due
    public HostThread(String name, Consumer<RuntimeException> broke, HostClock clock) {
        this.broke = Objects.requireNonNull(broke, "broke");
        this.clock = Objects.requireNonNull(clock, "clock");
        executor = Executors.newSingleThreadExecutor(Thread.ofVirtual().name(name).factory());
    }

    /// The clock its timers run on.
    public HostClock clock() {
        return clock;
    }

    /// Runs `task` on the thread; nothing once closed.
    public void post(Runnable task) {
        try {
            executor.execute(() -> guarded(task));
        } catch (RejectedExecutionException _) {
            // closed
        }
    }

    /// Runs `task` on the thread after `delay`, unless the returned [Delay] is cancelled first; nothing once
    /// closed.
    public Delay later(Duration delay, Runnable task) {
        var timer = new Timer(task);
        pending.add(timer);
        timer.scheduled = clock.schedule(delay, () -> post(timer::fire));
        return timer;
    }

    /// Runs what is posted already, then stops; the timers not due yet are cancelled.
    @Override
    public void close() {
        pending.forEach(Delay::cancel);
        executor.shutdown();
    }

    private void guarded(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            broke.accept(e);
        }
    }

    /// A task put off: [#fire()] runs it on the thread unless it was cancelled.
    private final class Timer implements Delay {

        private final Runnable task;
        private volatile boolean cancelled;
        private volatile Delay scheduled = Delay.NONE;

        Timer(Runnable task) {
            this.task = task;
        }

        void fire() {
            pending.remove(this);
            if (!cancelled) {
                task.run();
            }
        }

        @Override
        public void cancel() {
            cancelled = true;
            pending.remove(this);
            scheduled.cancel();
        }
    }
}
