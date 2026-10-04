package io.github.digitalsmile.gwent.tools.probe.analysis;

import io.github.digitalsmile.gwent.tools.probe.Samples;
import io.github.digitalsmile.gwent.tools.probe.model.AudioFacts;
import io.github.digitalsmile.gwent.tools.probe.model.FrameRate;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.stream.Collectors;

import static io.github.digitalsmile.gwent.tools.probe.Samples.loop;
import static io.github.digitalsmile.gwent.tools.probe.Samples.probed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutlierFinderTest {

    private final OutlierFinder finder = new OutlierFinder(Duration.ofMillis(250));

    @Test
    void identicalLoopsHaveNoFindings() {
        var analysis = finder.analyse(List.of(probed(loop("1.mp4", 20_000)), probed(loop("2.mp4", 20_100))));
        assertTrue(analysis.findings().isEmpty());
        assertEquals(Optional.of("h264 568×820 yuv420p"), analysis.reference().videoFormat());
        assertEquals(Optional.of(Samples.SIXTY), analysis.reference().frameRate());
        assertEquals(Optional.of("aac 44100 Hz 2 ch"), analysis.reference().audioFormat());
        assertEquals(Optional.of(Duration.ofMillis(20_000)), analysis.reference().medianDuration());
        assertEquals(2, analysis.transcode().size(), "H.264 and AAC have no built-in decoder");
    }

    @Test
    void namesEachKindOfDeviation() {
        var mono = new AudioFacts("aac", false, 44_100, 1, OptionalLong.empty());
        var analysis = finder.analyse(List.of(
                probed(loop("1.mp4", 20_000)),
                probed(loop("2.mp4", 20_000)),
                probed(loop("3.mp4", 20_000)),
                probed(loop("long.mp4", 30_000)),
                probed(Samples.facts("small.mp4", Optional.of(Duration.ofSeconds(20)),
                        Optional.of(Samples.video("h264", false, 284, 410)), Optional.of(Samples.aac()))),
                probed(Samples.facts("mute.mp4", Optional.of(Duration.ofSeconds(20)), Optional.of(Samples.h264()),
                        Optional.empty())),
                probed(Samples.facts("slow.mp4", Optional.of(Duration.ofSeconds(20)),
                        Optional.of(Samples.video("h264", false, 568, 820, new FrameRate(30, 1))), Optional.of(Samples.aac()))),
                probed(Samples.facts("mono.mp4", Optional.of(Duration.ofSeconds(20)), Optional.of(Samples.h264()),
                        Optional.of(mono))),
                probed(Samples.facts("blind.mp4", Optional.empty(), Optional.empty(), Optional.of(Samples.aac()))),
                new Unreadable(Samples.ROOT.resolve("broken.mp4"), "not playable media")));

        var byFile = analysis.findingsByFile();
        assertEquals(Map.of(
                        "blind.mp4", List.of(Deviation.NO_VIDEO, Deviation.NO_DURATION),
                        "broken.mp4", List.of(Deviation.UNREADABLE),
                        "long.mp4", List.of(Deviation.DURATION),
                        "mono.mp4", List.of(Deviation.AUDIO_FORMAT),
                        "mute.mp4", List.of(Deviation.NO_AUDIO),
                        "slow.mp4", List.of(Deviation.FRAME_RATE),
                        "small.mp4", List.of(Deviation.VIDEO_FORMAT)),
                byFile.entrySet().stream().collect(Collectors.toMap(
                        e -> e.getKey().getFileName().toString(),
                        e -> e.getValue().stream().map(Finding::deviation).toList())));
        assertEquals(1, analysis.unreadable());
        assertEquals("30000 ms (median 20000 ms)", byFile.get(Samples.ROOT.resolve("long.mp4")).getFirst().detail());
        assertEquals("h264 284×410 yuv420p", byFile.get(Samples.ROOT.resolve("small.mp4")).getFirst().detail());
    }

    @Test
    void audioIsNotExpectedWhenMostFilesHaveNone() {
        var silent = Samples.facts("1.webm", Optional.of(Duration.ofSeconds(20)), Optional.of(Samples.h264()),
                Optional.empty());
        var analysis = finder.analyse(List.of(probed(silent), probed(loop("2.mp4", 20_000)),
                probed(Samples.facts("3.webm", Optional.of(Duration.ofSeconds(20)), Optional.of(Samples.h264()),
                        Optional.empty()))));
        assertEquals(Optional.empty(), analysis.reference().audioFormat());
        assertTrue(analysis.findings().isEmpty());
    }

    @Test
    void formatsAreCountedMostCommonFirst() {
        var analysis = finder.analyse(List.of(
                probed(Samples.facts("a.webm", Optional.empty(), Optional.of(Samples.video("vp9", true, 1, 1)),
                        Optional.empty())),
                probed(loop("b.mp4", 1)),
                probed(loop("c.mp4", 1))));
        assertEquals(List.of("h264 568×820 yuv420p", "vp9 1×1 yuv420p"), List.copyOf(analysis.videoFormats().keySet()));
    }

    @Test
    void rejectsNegativeTolerance() {
        assertThrows(IllegalArgumentException.class, () -> new OutlierFinder(Duration.ofMillis(-1)));
    }
}
