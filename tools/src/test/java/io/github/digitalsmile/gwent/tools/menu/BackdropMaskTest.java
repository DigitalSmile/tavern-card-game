package io.github.digitalsmile.gwent.tools.menu;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The mask of what moves in a backdrop (ADR 0129): flames found by colour, their light spread
/// wide.
class BackdropMaskTest {

    private static final int WIDTH = 200;
    private static final int HEIGHT = 100;
    private static final int NIGHT = 0xFF141018;
    private static final int FLAME = 0xFFFFD070;
    private static final int MOONLIGHT = 0xFFC8D8FF;
    private static final int SUNSET = 0xFFF03010;

    @Test
    void aFlameIsBrightAndWarmButNotMoonlightOrARedSky() {
        assertEquals(1, BackdropMask.flame(FLAME), 1e-9);
        assertEquals(0, BackdropMask.flame(NIGHT), 1e-9);
        assertEquals(0, BackdropMask.flame(MOONLIGHT), 1e-9, "cold");
        assertEquals(0, BackdropMask.flame(SUNSET), 1e-9, "no yellow in it");
    }

    @Test
    void theFlamesAreRedAndTheirLightGreenSpreadingAroundThem() {
        var picture = new int[WIDTH * HEIGHT];
        Arrays.fill(picture, NIGHT);
        for (int y = 45; y < 55; y++) {
            for (int x = 45; x < 55; x++) {
                picture[y * WIDTH + x] = FLAME;
            }
            for (int x = 150; x < 160; x++) {
                picture[y * WIDTH + x] = MOONLIGHT;
            }
        }
        var mask = BackdropMask.of(picture, WIDTH, HEIGHT);
        assertTrue(red(mask[50 * WIDTH + 50]) > 240, "the flame");
        assertEquals(255, green(mask[50 * WIDTH + 50]), 3, "its light, brightest at it");
        assertTrue(green(mask[50 * WIDTH + 62]) > 60 && red(mask[50 * WIDTH + 62]) == 0, "its light beside it");
        assertEquals(0, red(mask[50 * WIDTH + 155]), "the window is no flame");
        assertTrue(green(mask[50 * WIDTH + 155]) < 5, "and far from the fire's light");
        assertEquals(0xFF, mask[0] >>> 24, "opaque");
    }

    @Test
    void theBlueIsTheHearthsShareOfTheLightNotTheCandles() {
        var picture = new int[WIDTH * HEIGHT];
        Arrays.fill(picture, NIGHT);
        // A hearth of 14 × 14 (1% of the picture) at the left, a candle of 2 × 4 at the right.
        fill(picture, 20, 43, 34, 57, FLAME);
        fill(picture, 170, 48, 172, 52, FLAME);
        var mask = BackdropMask.of(picture, WIDTH, HEIGHT);
        assertTrue(blue(mask[50 * WIDTH + 27]) > 240, "the hearth's own light: " + blue(mask[50 * WIDTH + 27]));
        assertTrue(blue(mask[50 * WIDTH + 171]) < 40, "the candle's: " + blue(mask[50 * WIDTH + 171]));
        assertTrue(red(mask[50 * WIDTH + 171]) > 200, "the candle is still flame");
        assertEquals(0, blue(mask[5 * WIDTH + 100]), "no share where there is no light");
    }

    @Test
    void aBigFireIsAPatchOfFlameCoveringATenthOfAPercent() {
        int width = 100;
        int height = 100;
        var flame = new double[width * height];
        for (int x = 0; x < 10; x++) {
            flame[50 * width + x] = 1;
        }
        for (int x = 20; x < 29; x++) {
            flame[50 * width + x] = 1;
        }
        flame[60 * width + 60] = BackdropMask.PATCH / 2;
        var big = BackdropMask.bigFires(flame, width, height);
        assertEquals(1, big[50 * width + 5], "ten pixels of ten thousand");
        assertEquals(0, big[50 * width + 25], "nine are a candle");
        assertEquals(0, big[60 * width + 60]);
    }

    @Test
    void aPictureWithoutFireHasAnEmptyMask() {
        var picture = new int[WIDTH * HEIGHT];
        Arrays.fill(picture, MOONLIGHT);
        assertTrue(Arrays.stream(BackdropMask.of(picture, WIDTH, HEIGHT)).allMatch(argb -> argb == 0xFF000000));
        assertThrows(IllegalArgumentException.class, () -> BackdropMask.of(picture, WIDTH, HEIGHT + 1));
    }

    private static void fill(int[] picture, int x0, int y0, int x1, int y1, int argb) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                picture[y * WIDTH + x] = argb;
            }
        }
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }

    private static int red(int argb) {
        return argb >>> 16 & 0xFF;
    }

    private static int green(int argb) {
        return argb >>> 8 & 0xFF;
    }
}
