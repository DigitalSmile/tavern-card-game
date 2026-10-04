package io.github.digitalsmile.gwent.tools.probe.report;

import io.github.digitalsmile.gwent.json.JsonNull;
import io.github.digitalsmile.gwent.tools.probe.Samples;
import io.github.digitalsmile.gwent.tools.probe.analysis.OutlierFinder;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static io.github.digitalsmile.gwent.tools.probe.Samples.loop;
import static io.github.digitalsmile.gwent.tools.probe.Samples.probed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProbeReportTest {

    private final ProbeReport report = new ProbeReport(Samples.ROOT, new OutlierFinder(Duration.ofMillis(250)).analyse(List.of(
            probed(loop("1.mp4", 20_000)),
            probed(loop("2.mp4", 21_000)),
            probed(loop("3.mp4", 20_000)),
            new Unreadable(Samples.ROOT.resolve("4.mp4"), "not playable media: garbage"))));

    @Test
    void jsonHasReferenceStatsFindingsAndEveryFile() {
        var json = report.json(List.of("gstreamer"));
        assertEquals(4, json.integer("files"));
        assertEquals(1, json.integer("unreadable"));
        assertEquals("h264 568×820 yuv420p", json.object("reference").string("video"));
        assertEquals(20_000, json.object("reference").integer("medianDurationMs"));
        assertEquals(21_000, json.object("durationMs").integer("max"));
        assertEquals(3, json.object("videoFormats").integer("h264 568×820 yuv420p"));
        assertEquals(List.of("1.mp4", "2.mp4", "3.mp4"), json.array("needsTranscode").map(v -> v.asText()));
        assertEquals(List.of("gstreamer"), json.array("decoderProviders").map(v -> v.asText()));
        assertEquals("60/1", json.object("reference").string("frameRate"));
        assertEquals(3, json.object("frameRates").integer("60/1"));

        var findings = json.array("findings");
        assertEquals(2, findings.size());
        assertEquals("2.mp4", findings.get(0).asObject().string("file"));
        assertEquals("DURATION", findings.get(0).asObject().string("deviation"));
        assertEquals("UNREADABLE", findings.get(1).asObject().string("deviation"));

        var first = json.array("probed").get(0).asObject();
        assertEquals("1.mp4", first.string("file"));
        assertEquals(568, first.object("video").integer("width"));
        assertEquals("60/1", first.object("video").string("frameRate"));
        assertEquals(1_200, first.object("video").integer("frameCount"));
        assertEquals(false, first.object("video").bool("builtInDecoder", true));
        assertEquals(44_100, first.object("audio").integer("sampleRate"));
        var broken = json.array("probed").get(3).asObject();
        assertEquals("not playable media: garbage", broken.string("error"));
    }

    @Test
    void absentValuesAreNull() {
        var empty = new ProbeReport(Samples.ROOT, new OutlierFinder(Duration.ZERO).analyse(List.of()));
        var json = empty.json(List.of());
        assertEquals(JsonNull.INSTANCE, json.get("durationMs"));
        assertEquals(JsonNull.INSTANCE, json.object("reference").get("video"));
    }

    @Test
    void textSummarisesAndListsOutliers() {
        var text = report.text();
        assertTrue(text.startsWith("Probed 4 files in premium (1 unreadable)"), text);
        assertTrue(text.contains("video     h264 568×820 yuv420p ×3"), text);
        assertTrue(text.contains("transcode 3 of 3 files"), text);
        assertTrue(text.contains("Outliers (2 files):"), text);
        assertTrue(text.contains("2.mp4") && text.contains("DURATION: 21000 ms (median 20000 ms)"), text);
        assertTrue(text.contains("frames    60/1 ×3"), text);
        assertTrue(text.contains("reference h264 568×820 yuv420p 60 fps |"), text);
        assertFalse(text.contains("GB-001"), "Goldberry reports frame rates now");
    }

    @Test
    void sizesAreHumanReadable() {
        assertEquals("1.5 KiB", ProbeReport.size(1536).replace(',', '.'));
        assertEquals("15.0 MiB", ProbeReport.size(15L * 1024 * 1024).replace(',', '.'));
        assertEquals("6.00 GiB", ProbeReport.size(6L * 1024 * 1024 * 1024).replace(',', '.'));
    }
}
