package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.image.Image;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/// Golden pictures of the GPU tests (ADR 0051): `src/test/resources/golden/<name>.png`, compared with
/// a tolerance, since drivers rasterise and resolve a little differently. A picture is rewritten
/// with `-Ptavern.golden.update`; a missing one fails with where the new picture was written.
final class Golden {

    /// How far a channel may be off before a pixel counts as different.
    static final int CHANNEL_TOLERANCE = 24;
    /// The share of pixels that may differ.
    static final double PIXEL_TOLERANCE = 0.01;

    private Golden() {
    }

    static void assertMatches(String name, Image picture) {
        var dir = Path.of(System.getProperty("tavern.golden.dir", "src/test/resources/golden"));
        var golden = dir.resolve(name + ".png");
        try {
            if (Boolean.getBoolean("tavern.golden.update")) {
                Files.createDirectories(dir);
                Files.write(golden, picture.encodePng());
                return;
            }
            var actual = Path.of("build", "reports", "golden", name + ".png");
            Files.createDirectories(actual.getParent());
            Files.write(actual, picture.encodePng());
            if (!Files.isRegularFile(golden)) {
                fail("no golden picture " + golden + "; this run's is " + actual.toAbsolutePath()
                        + " (rewrite with -Ptavern.golden.update)");
            }
            var expected = Image.decode(golden);
            assertEquals(expected.size(), picture.size(), name + ": size");
            double share = differing(expected, picture) / (double) (expected.width() * expected.height());
            assertTrue(share <= PIXEL_TOLERANCE, "%s: %.2f%% of the pixels differ from %s; this run's is %s"
                    .formatted(name, share * 100, golden, actual.toAbsolutePath()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// How many pixels differ by more than [#CHANNEL_TOLERANCE] in a channel.
    static int differing(Image a, Image b) {
        int count = 0;
        for (int y = 0; y < a.height(); y++) {
            for (int x = 0; x < a.width(); x++) {
                int p = a.argb(x, y);
                int q = b.argb(x, y);
                for (int shift = 0; shift < 32; shift += 8) {
                    if (Math.abs((p >>> shift & 0xFF) - (q >>> shift & 0xFF)) > CHANNEL_TOLERANCE) {
                        count++;
                        break;
                    }
                }
            }
        }
        return count;
    }
}
