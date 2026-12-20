package io.github.digitalsmile.tavern.sim.calibrate.progress;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/// Writes a round-robin's progress as lines: when it starts, then at most every `every` (and at each
/// tenth of the games), how many games are done, how long it has run and how long it may still take,
/// and when it ends, its pace. Each broken game gets a line of its own (ADR 0147).
public final class ConsoleProgress implements Progress {

    private final Consumer<String> out;
    private final LongSupplier nanos;
    private final long every;
    private final AtomicInteger done = new AtomicInteger();
    private volatile int total;
    private volatile long start;
    private long last;
    private int tenth;

    /// Lines to `out`, at most every `every` between the tenths, timed by `nanos` (`System::nanoTime`).
    public ConsoleProgress(Consumer<String> out, Duration every, LongSupplier nanos) {
        this.out = Objects.requireNonNull(out, "out");
        this.every = every.toNanos();
        this.nanos = Objects.requireNonNull(nanos, "nanos");
    }

    /// Lines to `out` at most every minute between the tenths.
    public ConsoleProgress(Consumer<String> out) {
        this(out, Duration.ofMinutes(1), System::nanoTime);
    }

    @Override
    public synchronized void started(int total) {
        this.total = total;
        this.start = nanos.getAsLong();
        this.last = start;
        this.tenth = 0;
        done.set(0);
        out.accept(String.format(Locale.ROOT, "  playing %,d games on %d cores", total,
                Runtime.getRuntime().availableProcessors()));
    }

    @Override
    public void played() {
        int count = done.incrementAndGet();
        long now = nanos.getAsLong();
        synchronized (this) {
            int reached = total == 0 ? 10 : count * 10 / total;
            if (count == total) {
                double seconds = Math.max(1e-9, (now - start) / 1e9);
                out.accept(String.format(Locale.ROOT, "  %,d games in %s, %.2f games a second", count,
                        clock(now - start), count / seconds));
            } else if (reached > tenth || now - last >= every) {
                long left = (long) ((now - start) * (double) (total - count) / count);
                out.accept(String.format(Locale.ROOT, "  %,d of %,d games (%d %%), %s so far, about %s to go", count,
                        total, count * 100 / total, clock(now - start), clock(left)));
            } else {
                return;
            }
            tenth = Math.max(tenth, reached);
            last = now;
        }
    }

    @Override
    public void broken(BrokenGame game) {
        synchronized (this) {
            out.accept("  broken: " + game.line());
        }
    }

    /// `nanos` as `h:mm:ss`.
    static String clock(long nanos) {
        long seconds = Math.max(0, nanos / 1_000_000_000L);
        return String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }
}
