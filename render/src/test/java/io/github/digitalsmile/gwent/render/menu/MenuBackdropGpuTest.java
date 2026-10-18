package io.github.digitalsmile.gwent.render.menu;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import io.github.digitalsmile.gwent.render.board.art.BoardPicture;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The menus' backdrop drawn by the GPU (ADR 0130): dark until a picture is there, coming out of
/// black, its flames moving while the rest holds nearly still, and the next room fading in; a big
/// fire's light breathing otherwise than a candle's, and a still under reduced motion (ADR 0131).
@Tag("gpu")
class MenuBackdropGpuTest {

    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static OffscreenGpu gpu;

    @BeforeAll
    static void open() {
        try {
            gpu = OffscreenGpu.open();
        } catch (IllegalStateException | UnsatisfiedLinkError e) {
            gpu = null;
        }
    }

    @AfterAll
    static void close() {
        if (gpu != null) {
            gpu.close();
        }
    }

    /// Two rooms: a brown one with a flame in its right half, a blue one without fire.
    private static BackdropLoader loader(Function<Path, BoardPicture> decoder) {
        var manifest = new BackdropManifest(List.of(
                new Backdrop("warm", "Warm", Path.of("warm.jpg"), Path.of("warm-mask.png")),
                new Backdrop("cold", "Cold", Path.of("cold.jpg"), Path.of("cold-mask.png"))));
        return new BackdropLoader(manifest, Runnable::run, decoder, Throwable::printStackTrace);
    }

    private static BoardPicture picture(Path path) {
        return picture(path, 0);
    }

    /// The pictures, the flame's light `hearth` a big fire's (255) or a candle's (0).
    private static BoardPicture picture(Path path, int hearth) {
        return switch (path.getFileName().toString()) {
            case "warm.jpg" -> BoardPicture.filled(512, 288, 0xFF806040);
            case "cold.jpg" -> BoardPicture.filled(512, 288, 0xFF2040A0);
            case "warm-mask.png" -> flameMask(hearth);
            default -> BoardPicture.filled(128, 72, 0xFF000000);
        };
    }

    /// A mask with a flame and its light in the right half's middle, the light `hearth` a big fire's.
    private static BoardPicture flameMask(int hearth) {
        var argb = new int[128 * 72];
        for (int y = 0; y < 72; y++) {
            for (int x = 0; x < 128; x++) {
                double d = Math.hypot(x - 96, y - 36);
                int flame = d < 10 ? 255 : 0;
                int light = (int) Math.max(0, 255 - d * 6);
                argb[y * 128 + x] = 0xFF000000 | flame << 16 | light << 8 | (light > 0 ? hearth : 0);
            }
        }
        var image = Image.ofArgb(128, 72, argb);
        return BoardPicture.of(image);
    }

    /// Frames of the backdrop at the given seconds (after a first frame at 0).
    private static List<Image> frames(MenuBackdrop backdrop, double... seconds) {
        var out = new ArrayList<Image>();
        try (var session = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface())
                .session(new Canvas3d(backdrop).continuous(true))) {
            session.frame();
            double now = 0;
            for (double at : seconds) {
                session.advance(Duration.ofNanos(Math.round((at - now) * 1e9)));
                now = at;
                out.add(session.frame());
            }
        }
        return out;
    }

    @Test
    void theCanvasIsTheMenusDarkUntilAPictureIsThere() {
        assumeTrue(gpu != null, "no GPU device");
        var waiting = new BackdropManifest(List.of(new Backdrop("warm", "Warm", Path.of("w.jpg"), Path.of("m.png"))));
        var never = new BackdropLoader(waiting, _ -> {
        }, MenuBackdropGpuTest::picture, Throwable::printStackTrace);
        var frame = frames(new MenuBackdrop(never, true), 1.0).getFirst();
        assertEquals(0x120D0A, frame.argb(WIDTH / 2, HEIGHT / 2) & 0xFFFFFF, 2);
    }

    @Test
    void theRoomComesOutOfBlackAndItsFlameMovesWhileTheRestHoldsStill() {
        assumeTrue(gpu != null, "no GPU device");
        var shots = frames(new MenuBackdrop(loader(MenuBackdropGpuTest::picture), true), 0.05, 3.0, 3.2, 3.4, 3.6);
        int dark = luminance(shots.get(0).argb(WIDTH / 3, HEIGHT / 2));
        int lit = luminance(shots.get(1).argb(WIDTH / 3, HEIGHT / 2));
        assertTrue(dark < lit / 3, "out of black: " + dark + " then " + lit);
        double flame = 0;
        double bare = 0;
        for (int i = 2; i < shots.size(); i++) {
            flame += change(shots.get(i - 1), shots.get(i), WIDTH * 3 / 4, HEIGHT / 2);
            bare += change(shots.get(i - 1), shots.get(i), WIDTH / 5, HEIGHT / 2);
        }
        assertTrue(flame > 4 * bare + 3, "the flame moves: " + flame + ", the bare wall: " + bare);
        int warm = shots.get(1).argb(WIDTH * 3 / 4, HEIGHT / 2);
        assertTrue(luminance(warm) > lit, "the flame glows over the wall: " + luminance(warm) + " against " + lit);
    }

    @Test
    void theNextRoomFadesInAtTheEndOfTheHold() {
        assumeTrue(gpu != null, "no GPU device");
        double middle = BackdropCycle.HOLD - BackdropCycle.FADE / 2;
        var shots = frames(new MenuBackdrop(loader(MenuBackdropGpuTest::picture), false), 2.0, middle,
                BackdropCycle.HOLD + 1);
        int warm = shots.get(0).argb(WIDTH / 3, HEIGHT / 2);
        int mixed = shots.get(1).argb(WIDTH / 3, HEIGHT / 2);
        int cold = shots.get(2).argb(WIDTH / 3, HEIGHT / 2);
        assertTrue(red(warm) > blue(warm) && blue(cold) > red(cold), "brown, then blue");
        assertTrue(red(mixed) < red(warm) && blue(mixed) > blue(warm) && blue(mixed) < blue(cold),
                "halfway between: " + Integer.toHexString(mixed));
    }

    @Test
    void aStillShowsTheFirstRoomAtOnceAndNothingMoves() {
        assumeTrue(gpu != null, "no GPU device");
        var backdrop = new MenuBackdrop(loader(MenuBackdropGpuTest::picture), true, true);
        assertTrue(backdrop.still());
        var shots = frames(backdrop, 0.05, 1.0, BackdropCycle.HOLD + 1);
        int lit = luminance(shots.get(1).argb(WIDTH / 3, HEIGHT / 2));
        assertTrue(luminance(shots.get(0).argb(WIDTH / 3, HEIGHT / 2)) >= lit - 2, "no fade out of black");
        assertEquals(0, change(shots.get(1), shots.get(2), WIDTH * 3 / 4, HEIGHT / 2), 0.01, "the flame at rest");
        int warm = shots.get(2).argb(WIDTH / 3, HEIGHT / 2);
        assertTrue(red(warm) > blue(warm), "still the first room after a hold: " + Integer.toHexString(warm));
    }

    @Test
    void aBigFiresLightBreathesOtherwiseThanACandles() {
        assumeTrue(gpu != null, "no GPU device");
        double[] times = {3.0, 3.25, 3.5, 3.75, 4.0, 4.25};
        var candle = frames(new MenuBackdrop(loader(path -> picture(path, 0)), false), times);
        var hearth = frames(new MenuBackdrop(loader(path -> picture(path, 255)), false), times);
        // In the light beside the flame, not in it.
        int x = WIDTH * 3 / 4 + 22;
        int y = HEIGHT / 2;
        double apart = 0;
        for (int i = 0; i < times.length; i++) {
            apart += Math.abs(luminance(candle.get(i).argb(x, y)) - luminance(hearth.get(i).argb(x, y)));
        }
        assertTrue(apart > 3, "the hearth's light keeps another rhythm: " + apart);
    }

    private static double change(Image a, Image b, int cx, int cy) {
        double sum = 0;
        for (int y = cy - 6; y <= cy + 6; y++) {
            for (int x = cx - 6; x <= cx + 6; x++) {
                sum += Math.abs(luminance(a.argb(x, y)) - luminance(b.argb(x, y)));
            }
        }
        return sum / 169;
    }

    private static int luminance(int argb) {
        return (int) Math.round(0.2126 * (argb >>> 16 & 0xFF) + 0.7152 * (argb >>> 8 & 0xFF) + 0.0722 * (argb & 0xFF));
    }

    private static int red(int argb) {
        return argb >>> 16 & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }
}
