package io.github.digitalsmile.gwent.app.spike;

import dev.goldberry.stats.FrameSummary;
import io.github.digitalsmile.gwent.render.gpu.RenderSample;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

/// The run's measurements (ADR 0038): what the board renderer spent recording each frame, beside
/// Goldberry's own summary of the window's frames.
public final class SpikeReport {

    private long[] cpuNanos = new long[1024];
    private int count;
    private RenderSample last;

    public void add(RenderSample sample) {
        Objects.requireNonNull(sample, "sample");
        if (count == cpuNanos.length) {
            cpuNanos = Arrays.copyOf(cpuNanos, count * 2);
        }
        cpuNanos[count++] = sample.cpuNanos();
        last = sample;
    }

    /// Frames the renderer drew.
    public int frames() {
        return count;
    }

    /// The mean of the renderer's CPU time per frame, in milliseconds; 0 before the first.
    public double meanMillis() {
        return count == 0 ? 0 : Arrays.stream(cpuNanos, 0, count).average().orElse(0) / 1e6;
    }

    /// The `quantile` (0..1) of the renderer's CPU time per frame, in milliseconds; 0 before the
    /// first. The first frame, which compiles the pipelines' state on many drivers, counts too.
    public double quantileMillis(double quantile) {
        if (count == 0) {
            return 0;
        }
        var sorted = Arrays.copyOf(cpuNanos, count);
        Arrays.sort(sorted);
        var index = (int) Math.min(count - 1, Math.max(0, Math.ceil(quantile * count) - 1));
        return sorted[index] / 1e6;
    }

    /// The report: how the window presented, the renderer's numbers, and Goldberry's summary.
    public String describe(String presentation, FrameSummary summary) {
        if (last == null) {
            return "Spike A: the board was never drawn. " + presentation + ".";
        }
        return String.format(Locale.ROOT,
                "Spike A: %s; %s, %d cards at %dx%d.%n"
                        + "  board renderer: %d frames, CPU per frame mean %.3f ms, p50 %.3f ms, p95 %.3f ms,"
                        + " max %.3f ms%n"
                        + "  window: %s",
                presentation, last.driver(), last.cards(), last.size().width(), last.size().height(),
                count, meanMillis(), quantileMillis(0.5), quantileMillis(0.95), quantileMillis(1),
                summary.describe());
    }
}
