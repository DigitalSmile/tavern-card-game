package io.github.digitalsmile.tavern.app.debug;

import dev.goldberry.Goldberry;
import dev.goldberry.Host;
import dev.goldberry.Overlay;
import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.event.EventLoop;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.stats.FrameStats;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widget.style.Corner;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.data.plot.Scale;
import dev.goldberry.widgets.text.Text;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

/// The window's performance readout. It takes the frame rate from Goldberry and samples system counters
/// off the UI thread. The window owns the widget across loading, menus and matches.
public final class PerformanceHud implements Widget.Stateful {

    static final String ID = "performance-hud";
    private static final float MARGIN = 4;
    static final Duration INTERVAL = Duration.ofSeconds(1);
    private static final double HISTORY_MILLIS = Duration.ofMinutes(1).toMillis();
    private static final double MIB = 1 << 20;

    private final Supplier<? extends CompletionStage<ResourceUsage>> read;

    PerformanceHud(Supplier<? extends CompletionStage<ResourceUsage>> read) {
        this.read = read;
    }

    public static void show(Host host) {
        new PerformanceHud(() -> Goldberry.async(ResourceUsage::read)).attach(host);
    }

    Overlay attach(Host host) {
        return host.overlay(this, Corner.BOTTOM_START, MARGIN);
    }

    @Override
    public State<?> createState() {
        return new Readout();
    }

    record Sample(double millis, double fps, ResourceUsage usage) {

        static final Sample UNAVAILABLE = new Sample(0, Double.NaN, ResourceUsage.UNAVAILABLE);

        static Sample of(double millis, FrameStats frames, ResourceUsage usage) {
            return new Sample(millis, frames.count() >= 2 ? frames.fps() : Double.NaN, usage);
        }
    }

    enum Metric {
        FPS("", Sample::fps),
        GPU("%", sample -> sample.usage().gpuPercent()),
        CPU("%", sample -> sample.usage().cpuPercent()),
        RAM(" MiB", sample -> sample.usage().residentBytes() / MIB);

        private final String unit;
        private final String id = "performance-" + name().toLowerCase(Locale.ROOT);
        private final ToDoubleFunction<Sample> measure;

        Metric(String unit, ToDoubleFunction<Sample> measure) {
            this.unit = unit;
            this.measure = measure;
        }

        private boolean percentage() {
            return this == GPU || this == CPU;
        }

        double value(Sample sample) {
            double value = measure.applyAsDouble(sample);
            return Double.isFinite(value) && value >= 0 && (!percentage() || value <= 100) ? value : Double.NaN;
        }

        String text(Sample sample) {
            double value = value(sample);
            return name() + " " + (Double.isFinite(value) ? Math.round(value) + unit : "N/A");
        }

        Widget reading(Sample latest, List<Sample> history) {
            var text = new Text(text(latest), Attributes.NONE.id(id + "-value"));
            var graph = new Canvas(new Trend(this, history), Attributes.NONE.id(id + "-history"));
            return new Column(text, graph);
        }
    }

    /// An immutable history snapshot for the renderer. All four graphs share the same time axis.
    record Trend(Metric metric, List<Sample> history) implements StyledPainter {

        private static final double INSET = 2;
        private static final int GRID = 0x287E6B53;
        private static final Stroke LINE = Stroke.round(1.5);

        @Override
        public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
            if (size.width() <= 2 * INSET || size.height() <= 2 * INSET) {
                return;
            }
            frame.fillRect(size.width() / 2, 0, 1, size.height(), GRID);
            frame.fillRect(0, size.height() / 2, size.width(), 1, GRID);
            var valid = history.stream().mapToDouble(metric::value).filter(Double::isFinite).summaryStatistics();
            if (valid.getCount() == 0) {
                return;
            }
            var elapsed = Scale.linear(-HISTORY_MILLIS, 0, INSET, size.width() - INSET);
            var level = Scale.linear(metric.percentage() ? 0 : valid.getMin(),
                    metric.percentage() ? 100 : valid.getMax(), size.height() - INSET, INSET);
            double latest = history.getLast().millis();
            var line = Path.builder();
            boolean connected = false;
            for (var sample : history) {
                double value = metric.value(sample);
                if (!Double.isFinite(value)) {
                    connected = false;
                    continue;
                }
                double x = elapsed.at(sample.millis() - latest);
                double y = level.at(value);
                if (connected) {
                    line.lineTo(x, y);
                } else {
                    line.moveTo(x, y);
                    frame.fillPath(Path.circle(x, y, 1.25), style.ink());
                }
                connected = true;
            }
            frame.strokePath(line.build(), LINE, style.ink());
        }
    }

    private static final class Readout extends State<PerformanceHud> {

        private final ArrayDeque<Sample> history = new ArrayDeque<>();
        private Optional<EventLoop.Timer> timer = Optional.empty();

        @Override
        protected void initState() {
            context().host().ifPresent(host -> timer = Optional.of(host.after(Duration.ZERO, () -> sample(host))));
        }

        private void sample(Host host) {
            // Rearm after delivery so a slow driver read can never start overlapping samples.
            widget().read.get().whenComplete((usage, failure) -> {
                if (!isMounted()) {
                    return;
                }
                var next = Sample.of(host.clock().nowMillis(), host.frames(),
                        failure == null ? usage : ResourceUsage.UNAVAILABLE);
                setState(() -> {
                    history.addLast(next);
                    // Age samples by elapsed time because driver reads can take longer than a tick.
                    while (next.millis() - history.getFirst().millis() > HISTORY_MILLIS) {
                        history.removeFirst();
                    }
                });
                timer = Optional.of(host.after(INTERVAL, () -> sample(host)));
            });
        }

        @Override
        protected void dispose() {
            timer.ifPresent(EventLoop.Timer::cancel);
        }

        @Override
        public Widget build(BuildContext context) {
            var samples = List.copyOf(history);
            var latest = samples.isEmpty() ? Sample.UNAVAILABLE : samples.getLast();
            var readings = Arrays.stream(Metric.values()).map(metric -> metric.reading(latest, samples)).toList();
            return new Row(readings, Attributes.NONE.id(ID));
        }
    }
}
