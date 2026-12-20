package io.github.digitalsmile.tavern.tools.probe.goldberry;

import io.github.digitalsmile.tavern.tools.probe.model.FrameRate;
import io.github.digitalsmile.tavern.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.tavern.tools.probe.model.ProbeOutcome.Unreadable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Probes tiny synthetic clips (ffmpeg `testsrc2` and a sine tone, checked in under
/// `src/test/resources/probe`) with Goldberry's media probe and native codecs.
class GoldberryProberTest {

    private static GoldberryProber prober;

    @BeforeAll
    static void loadNatives() {
        prober = new GoldberryProber();
    }

    @Test
    void h264AndAacAreReadButNeedATranscode() throws URISyntaxException {
        var outcome = assertInstanceOf(Probed.class, prober.probe(resource("tiny-h264-aac.mp4")));
        var facts = outcome.facts();
        var video = facts.video().orElseThrow();
        assertEquals("h264", video.codec());
        assertEquals(64, video.width());
        assertEquals(96, video.height());
        assertEquals(Optional.of("yuv420p"), video.pixelFormat(), "GB-002: pixel format from the H.264 stream");
        assertEquals(Optional.of(new FrameRate(60, 1)), video.frameRate(), "GB-001");
        assertEquals(OptionalLong.of(120), video.frameCount(), "MP4 records the frame count");
        var audio = facts.audio().orElseThrow();
        assertEquals("aac", audio.codec());
        assertEquals(44_100, audio.sampleRate());
        assertEquals(1, audio.channels());
        assertEquals(Duration.ofSeconds(2).toMillis(), facts.duration().orElseThrow().toMillis(), 50);
        assertFalse(video.builtInDecoder(), "H.264 uses an external decoder provider");
        assertFalse(audio.builtInDecoder());
        assertTrue(facts.bytes() > 0);
    }

    @Test
    void vp9AndOpusHaveBuiltInDecoders() throws URISyntaxException {
        var facts = assertInstanceOf(Probed.class, prober.probe(resource("tiny-vp9-opus.webm"))).facts();
        assertEquals("vp9", facts.video().orElseThrow().codec());
        assertEquals(Optional.empty(), facts.video().orElseThrow().pixelFormat(),
                "this WebM has no VP9 codec-private chroma metadata");
        assertEquals(Optional.of(new FrameRate(1_000_000_000, 33_333_333)), facts.video().orElseThrow().frameRate(),
                "WebM states its default frame duration in whole nanoseconds");
        assertEquals(OptionalLong.empty(), facts.video().orElseThrow().frameCount(), "WebM doesn't record it");
        assertEquals("opus", facts.audio().orElseThrow().codec());
        assertEquals(48_000, facts.audio().orElseThrow().sampleRate());
        assertTrue(facts.video().orElseThrow().builtInDecoder());
        assertTrue(facts.audio().orElseThrow().builtInDecoder());
    }

    @Test
    void garbageAndMissingFilesAreUnreadable() throws URISyntaxException {
        assertInstanceOf(Unreadable.class, prober.probe(resource("not-media.mp4")));
        var missing = resource("not-media.mp4").resolveSibling("absent.mp4");
        assertInstanceOf(Unreadable.class, prober.probe(missing));
    }

    private static Path resource(String name) throws URISyntaxException {
        return Path.of(Objects.requireNonNull(GoldberryProberTest.class.getResource("/probe/" + name), name).toURI());
    }
}
