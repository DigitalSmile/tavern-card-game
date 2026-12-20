package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.tournament.run.RunSession;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/// A Tournament Run open in the game (ADR 0169): its session and the background threads its Cup's other
/// Series are played on. Closing it stops them; the Run as saved goes on next time.
///
/// @param session  the Run's session
/// @param executor the background threads
public record RunPlay(RunSession session, ExecutorService executor) implements AutoCloseable {

    public RunPlay {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(executor, "executor");
    }

    /// Threads for the other Series: one fewer than the cores (at least one), daemons at the lowest
    /// priority, so the match on the screen and the Character the player faces keep their pace.
    public static ExecutorService background() {
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        var count = new AtomicInteger();
        return Executors.newFixedThreadPool(threads, task -> {
            var thread = new Thread(task, "tournament-" + count.incrementAndGet());
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        });
    }

    @Override
    public void close() {
        session.stop();
        executor.shutdownNow();
    }
}
