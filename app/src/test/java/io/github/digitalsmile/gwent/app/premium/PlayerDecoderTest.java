package io.github.digitalsmile.gwent.app.premium;

import dev.goldberry.gpu.video.PlaneLayout;
import dev.goldberry.gpu.video.VideoImage;
import dev.goldberry.media.picture.Picture;
import io.github.digitalsmile.gwent.app.card.face.FaceAssets;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// Goldberry's player on a real board stream of the premium bake (ADR 0072): pictures arrive as I420
/// planes at the stream's size and keep coming. Skipped without the bake.
class PlayerDecoderTest {

    private static final int CARD = 112101;

    @Test
    void aBoardStreamPlaysAsPlanes() throws InterruptedException {
        var stream = FaceAssets.locate().map(found -> PremiumAssets.in(found.root())).flatMap(assets -> assets.board(CARD));
        assumeTrue(stream.isPresent(), "no premium bake with card " + CARD);
        try (var decoder = new PlayerDecoder()) {
            decoder.open(stream.get());
            var first = await(decoder, Optional.empty());
            var image = assertInstanceOf(VideoImage.Planes.class, Pictures.image(first));
            assertEquals(PlaneLayout.I420, image.layout());
            assertEquals(270, image.width());
            assertEquals(388, image.height());
            var later = await(decoder, Optional.of(first));
            assertTrue(later.ptsNanos() > first.ptsNanos(), "it plays on");
            decoder.pause();
        }
    }

    /// The first picture shown that is not `before`, within five seconds.
    private static Picture await(PlayerDecoder decoder, Optional<Picture> before) throws InterruptedException {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (System.nanoTime() < deadline) {
            var shown = decoder.shown();
            if (shown.isPresent() && (before.isEmpty() || shown.get() != before.get())) {
                return shown.get();
            }
            Thread.sleep(5);
        }
        throw new AssertionError("no picture within five seconds");
    }
}
