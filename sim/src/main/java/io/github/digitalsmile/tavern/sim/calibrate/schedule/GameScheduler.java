package io.github.digitalsmile.tavern.sim.calibrate.schedule;

import io.github.digitalsmile.tavern.roster.concurrent.Waiting;
import io.github.digitalsmile.tavern.roster.concurrent.Waiting.Rethrown;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/// Runs a round-robin's games on a fixed number of threads (ADR 0174): every free thread takes the next
/// game, one at a time, the dearest first, so the run does not end on one thread playing a long stretch
/// of slow games while the others wait. Each result lands at its game's index, so the outcome does not
/// depend on the threads or the order the games ran in.
public final class GameScheduler {

    /// How the run waits for a thread: an interrupted wait stops it, a game's failure is thrown as it is.
    private static final Waiting WAITING = new Waiting(
            e -> new IllegalStateException("interrupted while the games ran", e), Rethrown.UNCHECKED,
            IllegalStateException::new);

    private final int threads;

    /// A scheduler on `threads` threads.
    ///
    /// @throws IllegalArgumentException when `threads` is not positive
    public GameScheduler(int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("a scheduler needs a thread: " + threads);
        }
        this.threads = threads;
    }

    /// A scheduler on every core.
    public static GameScheduler standard() {
        return new GameScheduler(Runtime.getRuntime().availableProcessors());
    }

    /// The threads it runs on.
    public int threads() {
        return threads;
    }

    /// The result of `job` for every index of `costs`, by index; the jobs run dearest first, each
    /// `costs[index]` an estimate of what `job(index)` takes.
    ///
    /// @throws RuntimeException the first a job threw; the jobs not yet started are dropped
    public <T> List<T> run(double[] costs, IntFunction<T> job) {
        int count = costs.length;
        int[] order = order(costs);
        var results = new AtomicReferenceArray<T>(count);
        var next = new AtomicInteger();
        var factory = Thread.ofPlatform().name("calibration-", 0).daemon(true).factory();
        try (var executor = Executors.newFixedThreadPool(Math.max(1, Math.min(threads, count)), factory)) {
            var workers = new ArrayList<Future<?>>();
            for (int worker = 0; worker < Math.min(threads, count); worker++) {
                workers.add(executor.submit(() -> {
                    for (int taken = next.getAndIncrement(); taken < count; taken = next.getAndIncrement()) {
                        int index = order[taken];
                        try {
                            results.set(index, job.apply(index));
                        } catch (RuntimeException | Error e) {
                            next.set(count);
                            throw e;
                        }
                    }
                    return null;
                }));
            }
            for (var worker : workers) {
                WAITING.get(worker);
            }
        }
        var list = new ArrayList<T>(count);
        for (int index = 0; index < count; index++) {
            list.add(results.get(index));
        }
        return list;
    }

    /// The indexes of `costs`, dearest first; equal costs in index order.
    static int[] order(double[] costs) {
        return IntStream.range(0, costs.length).boxed()
                .sorted(Comparator.<Integer>comparingDouble(index -> -costs[index]).thenComparingInt(index -> index))
                .mapToInt(Integer::intValue).toArray();
    }
}
