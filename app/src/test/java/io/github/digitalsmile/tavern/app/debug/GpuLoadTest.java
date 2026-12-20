package io.github.digitalsmile.tavern.app.debug;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GpuLoadTest {

    @Test
    void linuxReportsTheBusiestReadableDevice(@TempDir Path drm) throws IOException {
        writeCounter(drm, "card0", "1\n");
        writeCounter(drm, "card1", "36\n");
        writeCounter(drm, "card2", "unavailable\n");
        Files.createDirectories(drm.resolve("card3/device"));

        assertEquals(36, GpuLoad.drmLoad(drm));
        assertEquals(-1, GpuLoad.drmLoad(drm.resolve("missing")));
    }

    @Test
    void nvidiaOutputCanHaveSeveralDevicesOrMissingCounters() {
        assertEquals(61, GpuLoad.nvidiaLoad("69%\n61\n[N/A]\n15\n104\n"));
        assertEquals(0, GpuLoad.nvidiaLoad("[N/A]\n0\n"));
        assertEquals(-1, GpuLoad.nvidiaLoad("[N/A]\n"));
    }

    @Test
    void windowsSumsProcessesSharingAnEngineAndKeepsParallelEnginesSeparate() {
        var header = "\"(PDH-CSV 4.0)\",\"%s\",\"%s\",\"%s\",\"%s\"\n".formatted(
                engine(1, 0, 0, "3D"), engine(2, 0, 0, "3D"), engine(1, 0, 1, "Copy"), engine(1, 1, 0, "3D"));
        var sample = "\"11/28/2026 12:00:00.000\",\"32.5\",\"17.5\",\"49.8\",\"19.0\"\n";
        assertEquals(50, GpuLoad.windowsLoad(header + sample));
        assertEquals(-1, GpuLoad.windowsLoad(header));
    }

    private static String engine(int pid, int device, int engine, String kind) {
        return "\\\\HOST\\GPU Engine(pid_%d_luid_0x00000000_0x0000ABCD_phys_%d_eng_%d_engtype_%s)\\Utilization Percentage"
                .formatted(pid, device, engine, kind);
    }

    private static void writeCounter(Path drm, String card, String value) throws IOException {
        var device = Files.createDirectories(drm.resolve(card).resolve("device"));
        Files.writeString(device.resolve("gpu_busy_percent"), value);
    }
}
