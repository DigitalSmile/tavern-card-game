package io.github.digitalsmile.gwent.app.spike;

import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.window.Presentation;
import dev.goldberry.stats.FrameSummary;
import io.github.digitalsmile.gwent.render.gpu.RenderSample;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpikeReportTest {

    private static RenderSample sample(long frame, double millis) {
        return new RenderSample(frame, 29, (long) (millis * 1e6), new PhysicalSize(1600, 900), "vulkan");
    }

    @Test
    void anEmptyRunSaysSo() {
        var report = new SpikeReport();
        assertEquals(0, report.meanMillis());
        assertEquals(0, report.quantileMillis(0.95));
        assertTrue(report.describe("GPU", FrameSummary.NONE).contains("never drawn"));
    }

    @Test
    void meanAndQuantilesOverEveryFrame() {
        var report = new SpikeReport();
        for (var i = 1; i <= 2000; i++) {
            report.add(sample(i, i % 100 == 0 ? 10 : 1));
        }
        assertEquals(2000, report.frames());
        assertEquals(1.09, report.meanMillis(), 1e-9);
        assertEquals(1, report.quantileMillis(0.5), 1e-9);
        assertEquals(1, report.quantileMillis(0.95), 1e-9);
        assertEquals(10, report.quantileMillis(1), 1e-9);
        var text = report.describe("Presents through the GPU (vulkan)", new FrameSummary(2000, 3, 2.5, 9, 60));
        assertTrue(text.contains("vulkan, 29 cards at 1600x900"), text);
        assertTrue(text.contains("2000 frames, CPU per frame mean 1.090 ms"), text);
        assertTrue(text.contains("2000 frame(s) painted, 3 late"), text);
    }

    @Test
    void describesBothPresentations() {
        assertEquals("Presents through the GPU (vulkan)", SpikeA.describe(new Presentation.Gpu("vulkan")));
        assertEquals("Presents on the CPU: off", SpikeA.describe(new Presentation.Cpu("off")));
    }
}
