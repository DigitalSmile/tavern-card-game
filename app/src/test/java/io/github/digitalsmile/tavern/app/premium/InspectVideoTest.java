package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.audio.SilentAudioSink;
import io.github.digitalsmile.tavern.app.card.face.FaceAssets;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class InspectVideoTest {

    private static final int CARD = 112101;

    @Test
    void aCardWithoutAnInspectStreamPlaysNothingAndMakesNoPlayer() {
        var made = new AtomicInteger();
        try (var video = new InspectVideo(_ -> Optional.empty(), () -> {
            made.incrementAndGet();
            return MediaPlayer.builder().sink(SilentAudioSink::new).build();
        }, Runnable::run)) {
            assertTrue(video.play(5, () -> {
            }).isEmpty());
            video.stop();
        }
        assertEquals(0, made.get());
    }

    /// Goldberry's player on card 112101's real inspect stream (AV1 with Opus): it plays, looping, at
    /// the inspect view's volume, and says so once. Skipped without the bake.
    @Test
    void anInspectStreamPlaysAndSaysSoOnce() throws InterruptedException {
        var assets = FaceAssets.locate().map(found -> PremiumAssets.in(found.root())).orElse(PremiumAssets.NONE);
        assumeTrue(assets.inspect(CARD).isPresent(), "no premium bake with card " + CARD);
        var playing = new CountDownLatch(1);
        var told = new AtomicInteger();
        try (var video = new InspectVideo(assets::inspect, () -> MediaPlayer.builder().sink(SilentAudioSink::new).build(),
                Runnable::run)) {
            var player = video.play(CARD, () -> {
                told.incrementAndGet();
                playing.countDown();
            }).orElseThrow();
            assertTrue(playing.await(5, TimeUnit.SECONDS), "it plays");
            assertTrue(player.looping());
            assertEquals(InspectVideo.VOLUME, player.status().volume());
            Thread.sleep(300);
            assertEquals(1, told.get(), "said once");
            video.stop();
        }
    }

    @Test
    void aPreviewPlayerIsSilentAndAVolumeIsBetweenNoneAndFull() {
        assertThrows(IllegalArgumentException.class, () -> new InspectVideo(_ -> Optional.empty(), () -> {
            throw new AssertionError("no player");
        }, Runnable::run, 1.5f));
        var silent = new InspectVideo(_ -> Optional.empty(), () -> {
            throw new AssertionError("no player for a card without a stream");
        }, Runnable::run, 0);
        assertEquals(Optional.empty(), silent.play(1, () -> {
        }));
    }
}
