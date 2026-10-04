package io.github.digitalsmile.gwent.tools.probe.model;

import io.github.digitalsmile.gwent.tools.probe.Samples;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MediaFactsTest {

    @Test
    void formatsNameCodecSizeAndPixelFormat() {
        assertEquals("h264 568×820 yuv420p", Samples.h264().format());
        assertEquals("aac 44100 Hz 2 ch", Samples.aac().format());
        var noPixelFormat = new VideoFacts("vp9", true, 10, 20, Optional.empty(), OptionalLong.empty(), Optional.empty(),
                Optional.empty(), OptionalLong.empty());
        assertEquals("vp9 10×20", noPixelFormat.format());
    }

    @Test
    void playableOnlyWhenEveryTrackHasABuiltInDecoder() {
        var vp9 = Samples.video("vp9", true, 568, 820);
        var opus = new AudioFacts("opus", true, 48_000, 2, OptionalLong.empty());
        assertFalse(Samples.loop("1.mp4", 20_000).playableAsIs());
        assertTrue(Samples.facts("2.webm", Optional.empty(), Optional.of(vp9), Optional.of(opus)).playableAsIs());
        assertFalse(Samples.facts("3.webm", Optional.empty(), Optional.of(vp9), Optional.of(Samples.aac())).playableAsIs());
        assertTrue(Samples.facts("4.webm", Optional.empty(), Optional.of(vp9), Optional.empty()).playableAsIs());
    }

    @Test
    void rejectsNegativeSizes() {
        assertThrows(IllegalArgumentException.class,
                () -> new MediaFacts(Path.of("x"), -1, Optional.empty(), Optional.empty(), Optional.empty()));
    }
}
