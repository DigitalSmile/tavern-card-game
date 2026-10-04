package io.github.digitalsmile.gwent.tools.premium.frames;

import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.PlaybackState;
import dev.goldberry.media.audio.SilentAudioSink;
import dev.goldberry.media.io.Source;
import dev.goldberry.media.picture.PictureForm;
import dev.goldberry.media.picture.VideoPicture;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// [FrameSource] over Goldberry's `MediaPlayer`: the video is opened paused, and for each time
/// the player seeks accurately and hands over the picture shown there. Only codecs Goldberry
/// decodes work, so this reads the baked streams, never the H.264 sources.
///
/// Read the board stream (no audio): with an audio track, a paused seek into the last two seconds
/// never shows a picture (docs/goldberry-issues.md, GB-004).
public final class GoldberryFrames implements FrameSource {

    /// How long one picture may take to arrive after a seek.
    public static final Duration PICTURE_TIMEOUT = Duration.ofSeconds(10);
    /// How far the picture shown may lie from the time asked for.
    static final Duration FRAME_TOLERANCE = Duration.ofMillis(20);

    @Override
    public List<BufferedImage> frames(Path video, List<Duration> times) throws IOException {
        try (var player = MediaPlayer.builder().sink(SilentAudioSink::new).build();
             var _ = player.attachView(PictureForm.CONVERTED)) {
            player.open(Source.of(video));
            player.pause();
            var frames = new ArrayList<BufferedImage>(times.size());
            for (var time : times) {
                player.seek(time);
                frames.add(copy(await(player, video, time)));
            }
            return frames;
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("could not decode " + video + ": " + e.getMessage(), e);
        }
    }

    /// Waits for the picture covering `time`: an accurate seek shows the picture whose span holds
    /// it, so its timestamp lies within one frame of `time` (container timestamps are rounded to
    /// milliseconds, so the bound is a 60 fps frame plus rounding).
    private static VideoPicture await(MediaPlayer player, Path video, Duration time) throws IOException {
        long deadline = System.nanoTime() + PICTURE_TIMEOUT.toNanos();
        long wanted = time.toNanos();
        while (System.nanoTime() < deadline) {
            if (player.status().state() == PlaybackState.ERROR) {
                throw new IOException("Goldberry could not play " + video + ": " + player.status());
            }
            Optional<VideoPicture> picture = player.currentPicture();
            if (picture.isPresent() && Math.abs(picture.get().ptsNanos() - wanted) <= FRAME_TOLERANCE.toNanos()) {
                return picture.get();
            }
            sleepBriefly();
        }
        throw new IOException("no picture at " + time.toMillis() + " ms of " + video + " within " + PICTURE_TIMEOUT);
    }

    private static void sleepBriefly() throws IOException {
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while waiting for a picture", e);
        }
    }

    /// Copies the borrowed premultiplied BGRA pixels (opaque, so premultiplication is moot).
    static BufferedImage copy(VideoPicture picture) {
        var image = new BufferedImage(picture.width(), picture.height(), BufferedImage.TYPE_INT_RGB);
        var pixels = picture.pixels().order(ByteOrder.LITTLE_ENDIAN);
        int[] row = new int[picture.width()];
        for (int y = 0; y < picture.height(); y++) {
            pixels.position(y * picture.stride());
            pixels.asIntBuffer().get(row);
            image.setRGB(0, y, picture.width(), 1, row, 0, picture.width());
        }
        return image;
    }
}
