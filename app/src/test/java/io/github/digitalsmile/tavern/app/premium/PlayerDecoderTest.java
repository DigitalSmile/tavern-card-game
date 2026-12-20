package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.codec.PixelFormat;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.media.picture.VideoPlanes;
import io.github.digitalsmile.tavern.app.card.face.FaceAssets;
import io.github.digitalsmile.tavern.host.fixture.Eventually;
import org.junit.jupiter.api.Test;

import java.time.Duration;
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
    void aBoardStreamPlaysAsPlanes() {
        var stream = FaceAssets.locate().map(found -> PremiumAssets.in(found.root())).flatMap(assets -> assets.board(CARD));
        assumeTrue(stream.isPresent(), "no premium bake with card " + CARD);
        try (var decoder = new PlayerDecoder()) {
            decoder.open(stream.get());
            var first = await(decoder, Optional.empty());
            var planes = assertInstanceOf(VideoPlanes.class, first);
            assertEquals(PixelFormat.I420, planes.format());
            assertEquals(270, planes.width());
            assertEquals(388, planes.height());
            var later = await(decoder, Optional.of(first));
            assertTrue(later.ptsNanos() > first.ptsNanos(), "it plays on");
            decoder.pause();
        }
    }

    /// The first picture shown that is not `before`, within five seconds.
    private static Picture await(PlayerDecoder decoder, Optional<Picture> before) {
        return Eventually.value(() -> decoder.shown().filter(shown -> before.isEmpty() || shown != before.get()),
                "a new picture", Duration.ofSeconds(5));
    }
}
