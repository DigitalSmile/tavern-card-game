package io.github.digitalsmile.tavern.tools.grabber;

import io.github.digitalsmile.tavern.tools.grabber.manifest.ManifestEntry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrabReportTest {

    @Test
    void countsAndExitCode() {
        var report = GrabReport.of(2, List.of(
                new ManifestEntry("art", "u", "a", ManifestEntry.OK, 1, "", ""),
                new ManifestEntry("art", "u", "b", ManifestEntry.MISSING, 0, "", "HTTP 404"),
                new ManifestEntry("audio", "u", "c", ManifestEntry.FAILED, 0, "", "HTTP 500")));

        assertEquals(1, report.count("art", ManifestEntry.OK));
        assertEquals(0, report.count("ui", ManifestEntry.OK));
        assertEquals(2, report.exitCode());
        assertTrue(report.render().contains("1 failed"));
    }

    @Test
    void missingFilesAreNotFailures() {
        var report = GrabReport.of(1, List.of(new ManifestEntry("premium", "u", "p", ManifestEntry.MISSING, 0, "", "")));

        assertEquals(0, report.exitCode());
    }

    @Test
    void humanBytes() {
        assertEquals("512 B", Progress.humanBytes(512));
        assertEquals("1.5 KiB", Progress.humanBytes(1536));
        assertEquals("2.0 GiB", Progress.humanBytes(2L * 1024 * 1024 * 1024));
    }
}
