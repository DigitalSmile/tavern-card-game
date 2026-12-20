package io.github.digitalsmile.tavern.tools.premium.frames;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// Decodes the checked-in VP9 + Opus clips (ffmpeg `testsrc2` and a sine tone, 64×96, 60 fps;
/// 1 s and 6 s) with the real natives.
class GoldberryFramesTest {

    private final GoldberryFrames frames = new GoldberryFrames();

    @Test
    void decodesThePicturesAtTheTimesAskedFor() throws Exception {
        var pictures = frames.frames(clip(), List.of(Duration.ZERO, Duration.ofMillis(500), Duration.ofMillis(100)));
        assertEquals(3, pictures.size());
        for (var picture : pictures) {
            assertEquals(64, picture.getWidth());
            assertEquals(96, picture.getHeight());
        }
        // testsrc2 animates, so different times are different pictures
        assertNotEquals(checksum(pictures.get(0)), checksum(pictures.get(1)));
        assertNotEquals(checksum(pictures.get(1)), checksum(pictures.get(2)));
    }

    @Test
    void picturesNearTheEndOfAStreamWithAudioArrive() throws Exception {
        // GB-004: a paused seek into the last ~2 s of a source with audio used to show no picture
        var times = List.of(Duration.ofMillis(4_500), Duration.ofMillis(5_500), Duration.ofMillis(5_900));
        var pictures = frames.frames(clip("tiny-vp9-opus-6s.webm"), times);
        assertEquals(3, pictures.size());
        assertNotEquals(checksum(pictures.get(1)), checksum(pictures.get(2)));
    }

    @Test
    void aMissingFileIsAnIoError() throws Exception {
        var missing = clip().resolveSibling("absent.webm");
        assertThrows(IOException.class, () -> frames.frames(missing, List.of(Duration.ZERO)));
    }

    private static long checksum(BufferedImage image) {
        long sum = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                sum = sum * 31 + image.getRGB(x, y);
            }
        }
        return sum;
    }

    private static Path clip() throws URISyntaxException {
        return clip("tiny-vp9-opus.webm");
    }

    private static Path clip(String name) throws URISyntaxException {
        return Path.of(Objects.requireNonNull(GoldberryFramesTest.class.getResource("/probe/" + name), name).toURI());
    }
}
