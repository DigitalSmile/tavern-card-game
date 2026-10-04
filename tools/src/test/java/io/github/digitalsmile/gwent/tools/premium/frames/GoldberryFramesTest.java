package io.github.digitalsmile.gwent.tools.premium.frames;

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

/// Decodes the checked-in 1 s VP9 clip (ffmpeg `testsrc2`, 64×96, 60 fps) with the real natives.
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
        return Path.of(Objects.requireNonNull(GoldberryFramesTest.class.getResource("/probe/tiny-vp9-opus.webm")).toURI());
    }
}
