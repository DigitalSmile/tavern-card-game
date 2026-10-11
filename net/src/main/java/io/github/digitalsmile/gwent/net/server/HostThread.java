package io.github.digitalsmile.gwent.net.server;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/// The one thread a host's state lives on (ADR 0197, ADR 0199): the connections and the timers only
/// post to it, so a match or a lobby is never touched by two threads. A task that throws hands its
/// exception to the owner's handler; once closed, nothing posted or scheduled runs.
public final class HostThread implements AutoCloseable {

    private final ScheduledThreadPoolExecutor executor;
    private final Consumer<RuntimeException> broke;

    /// @param name  the thread's name
    /// @param broke what to do when a task throws
    public HostThread(String name, Consumer<RuntimeException> broke) {
        this.broke = Objects.requireNonNull(broke, "broke");
        executor = new ScheduledThreadPoolExecutor(1, Thread.ofVirtual().name(name).factory());
        // a closed host's timers and graces do not run, nor hold a thread
        executor.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
        executor.setRemoveOnCancelPolicy(true);
    }

    /// Runs `task` on the thread; nothing once closed.
    public void post(Runnable task) {
        try {
            executor.execute(() -> guarded(task));
        } catch (RejectedExecutionException _) {
            // closed
        }
    }

    /// Runs `task` on the thread after `delay`; nothing once closed.
    public void later(Duration delay, Runnable task) {
        try {
            executor.schedule(() -> guarded(task), Math.max(0, delay.toNanos()), TimeUnit.NANOSECONDS);
        } catch (RejectedExecutionException _) {
            // closed
        }
    }

    /// Runs what is posted already, then stops.
    @Override
    public void close() {
        executor.shutdown();
    }

    private void guarded(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            broke.accept(e);
        }
    }
}
