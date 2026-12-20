package io.github.digitalsmile.tavern.app.debug;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.stats.FrameStats;
import dev.goldberry.widget.style.Corner;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Spacer;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.fixture.UiSession;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static io.github.digitalsmile.tavern.render.fixture.Pixels.red;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerformanceHudTest {

    @Test
    void formatsMeasurementsAndKeepsZeroDistinctFromUnavailable() {
        var frames = FrameStats.of(59.8, 16.7, 2, 60);
        var measured = PerformanceHud.Sample.of(0, frames, new ResourceUsage(18.8, 0, 256L << 20));
        assertEquals(List.of("FPS 60", "GPU 0%", "CPU 19%", "RAM 256 MiB"), readings(measured));
        var unavailable = PerformanceHud.Sample.of(0, FrameStats.none(), ResourceUsage.UNAVAILABLE);
        assertEquals(List.of("FPS N/A", "GPU N/A", "CPU N/A", "RAM N/A"), readings(unavailable));
        assertTrue(Double.isNaN(PerformanceHud.Metric.GPU.value(unavailable)));
    }

    @Test
    void refreshesWithoutOverlappingSamplesAndStopsWhenRemoved() {
        var reads = new ArrayList<CompletableFuture<ResourceUsage>>();
        try (var session = UiSession.open(640, 160, new Text("Game"))) {
            var overlay = queuedHud(reads).attach(session.host());
            session.advance(PerformanceHud.INTERVAL.multipliedBy(2));
            assertEquals(1, reads.size());
            assertEquals("GPU N/A", text(session, "gpu"));

            reads.getFirst().complete(new ResourceUsage(3, 17, 58L << 20));
            assertEquals("GPU 17%", text(session, "gpu"));
            assertEquals("RAM 58 MiB", text(session, "ram"));
            session.advance(PerformanceHud.INTERVAL);
            assertEquals(2, reads.size());

            overlay.remove();
            session.frame();
            reads.getLast().complete(new ResourceUsage(4, 18, 57L << 20));
            session.advance(PerformanceHud.INTERVAL.multipliedBy(2));
            assertTrue(session.byId(PerformanceHud.ID).isEmpty());
            assertEquals(2, reads.size());
        }
    }

    @Test
    void historyKeepsTheLastMinuteEvenWhenSamplesAreSlow() {
        var reads = new ArrayList<CompletableFuture<ResourceUsage>>();
        try (var session = UiSession.open(640, 160, new Text("Game"))) {
            queuedHud(reads).attach(session.host());
            session.advance(Duration.ZERO);
            reads.getFirst().complete(new ResourceUsage(3, 17, 58L << 20));
            session.advance(Duration.ofMinutes(1));
            reads.getLast().complete(ResourceUsage.UNAVAILABLE);
            assertEquals(List.of(0.0, 60_000.0), times(session, "gpu"));

            session.advance(PerformanceHud.INTERVAL);
            reads.getLast().complete(new ResourceUsage(4, 18, 57L << 20));
            var expected = List.of(60_000.0, 61_000.0);
            assertEquals(expected, times(session, "gpu"));
            assertEquals(expected, times(session, "fps"));
            assertEquals(expected, times(session, "cpu"));
            assertEquals(expected, times(session, "ram"));
        }
    }

    @Test
    void theGraphLeavesAGapForAnUnavailableReading() {
        var halfLoad = new ResourceUsage(0, 50, 0);
        var history = List.of(new PerformanceHud.Sample(0, 60, halfLoad),
                new PerformanceHud.Sample(10_000, 60, halfLoad),
                new PerformanceHud.Sample(30_000, 60, ResourceUsage.UNAVAILABLE),
                new PerformanceHud.Sample(50_000, 60, halfLoad),
                new PerformanceHud.Sample(60_000, 60, halfLoad));
        var graph = new Canvas(new PerformanceHud.Trend(PerformanceHud.Metric.GPU, history));
        var stylesheet = Stylesheet.parse(CascadeLayer.APPLICATION,
                "canvas { width: 120px; height: 24px; color: white; background-color: black; }");
        var picture = Offscreen.of(120, 24).stylesheets(List.of(stylesheet)).render(graph);
        assertTrue(red(picture.argb(10, 12)) > 128, "the first segment sits at 50%");
        assertTrue(red(picture.argb(60, 12)) < 64, "only the faint grid sits between the segments");
        assertTrue(red(picture.argb(110, 12)) > 128, "the last segment sits at 50%");
    }

    @Test
    void bottomLeftReadoutLetsClicksReachTheControlBeneath() {
        var pressed = new AtomicInteger();
        var game = new Column(new Spacer(), new Button("Game", pressed::incrementAndGet));
        try (var session = UiSession.open(640, 160, game)) {
            var before = session.frame();
            var hud = new PerformanceHud(() -> CompletableFuture.completedFuture(ResourceUsage.UNAVAILABLE));
            assertEquals(Corner.BOTTOM_START, hud.attach(session.host()).corner());
            var after = session.frame();
            assertEquals(before.argb(24, 16), after.argb(24, 16));
            assertNotEquals(before.argb(24, 148), after.argb(24, 148));
            session.click(24, 148);
            assertEquals(1, pressed.get());
        }
    }

    private static PerformanceHud queuedHud(List<CompletableFuture<ResourceUsage>> reads) {
        return new PerformanceHud(() -> {
            var read = new CompletableFuture<ResourceUsage>();
            reads.add(read);
            return read;
        });
    }

    private static List<String> readings(PerformanceHud.Sample sample) {
        return Arrays.stream(PerformanceHud.Metric.values()).map(metric -> metric.text(sample)).toList();
    }

    private static String text(Session session, String metric) {
        session.frame();
        return ((Text) session.byId("performance-" + metric + "-value").orElseThrow().widget()).content();
    }

    private static List<Double> times(Session session, String metric) {
        session.frame();
        var canvas = (Canvas) session.byId("performance-" + metric + "-history").orElseThrow().widget();
        var trend = (PerformanceHud.Trend) canvas.painter();
        return trend.history().stream().map(PerformanceHud.Sample::millis).toList();
    }
}
