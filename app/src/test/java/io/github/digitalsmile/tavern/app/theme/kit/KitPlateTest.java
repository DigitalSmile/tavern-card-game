package io.github.digitalsmile.tavern.app.theme.kit;

import dev.goldberry.image.Image;
import dev.goldberry.paint.Frame;
import dev.goldberry.render.PixelBuffer;
import dev.goldberry.render.model.DisplayScale;
import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.model.PixelFormat;
import io.github.digitalsmile.tavern.app.theme.kit.KitSprite.Insets;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A kit sprite cut in nine for a painter (ADR 0164, GB-032).
class KitPlateTest {

    /// The kit's name plate: 995 × 113 drawn at 2×, its pointed ends 64 pixels long.
    private static final KitSprite NAME_PLATE = new KitSprite("name-plate", Path.of("name_plate.png"), 995, 113, 2,
            Optional.of(new Insets(64, 22, 64, 22)));

    /// A sprite of opaque red, 20 pixels square, cut 5 in from every edge.
    private static final KitSprite RED = new KitSprite("red", Path.of("red.png"), 20, 20, 1,
            Optional.of(new Insets(5, 5, 5, 5)));

    private static Image red() {
        var argb = new int[20 * 20];
        Arrays.fill(argb, 0xFFFF0000);
        return Image.ofArgb(20, 20, argb);
    }

    /// The pixel at `x`, `y` of `buffer` as `0xAARRGGBB` (premultiplied BGRA in memory).
    private static int pixel(PixelBuffer buffer, int x, int y) {
        return buffer.pixels().getInt(y * buffer.stride() + x * 4);
    }

    @Test
    void eachSideIsItsInsetAtLayoutSizeTimesTheFactorAsTheStylesheetDrawsIt() {
        var plate = new KitPlate(NAME_PLATE, Optional::empty);
        assertEquals(new KitPlate.Sides(16, 5.5, 16, 5.5), plate.sides(0.5));
        assertEquals(new KitPlate.Sides(32, 11, 32, 11), plate.sides(1), "at 2×, a layout pixel is two");
    }

    @Test
    void aSpriteDrawnWholeIsNoPlate() {
        var whole = new KitSprite("close", Path.of("close.png"), 96, 94, 1, Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> new KitPlate(whole, Optional::empty));
    }

    @Test
    void nothingIsDrawnWhileThePictureIsOnItsWayThenThePlateFillsItsRectangle() {
        // given: a 40 × 40 frame
        var buffer = PixelBuffer.allocate(new PhysicalSize(40, 40), PixelFormat.BGRA32_PREMULTIPLIED);
        var frame = Frame.over(buffer, DisplayScale.ONE, 0);
        try {
            frame.fill(0);
            // when: the picture has not come, then it has
            boolean early = new KitPlate(RED, Optional::empty).draw(frame, 10, 10, 20, 20, 1, 1);
            boolean drawn = new KitPlate(RED, () -> Optional.of(red())).draw(frame, 10, 10, 20, 20, 1, 1);
            // then: the first says so for its caller to stand in; the second covers its rectangle alone
            assertFalse(early);
            assertTrue(drawn);
        } finally {
            frame.end();
        }
        assertEquals(0xFFFF0000, pixel(buffer, 20, 20), "the middle");
        assertEquals(0xFFFF0000, pixel(buffer, 11, 11), "a corner");
        assertEquals(0, pixel(buffer, 5, 5), "outside");
        assertEquals(0, pixel(buffer, 35, 20), "outside");
    }

    @Test
    void anEmptyRectangleDrawsNothing() {
        var buffer = PixelBuffer.allocate(new PhysicalSize(8, 8), PixelFormat.BGRA32_PREMULTIPLIED);
        var frame = Frame.over(buffer, DisplayScale.ONE, 0);
        try {
            assertFalse(new KitPlate(RED, () -> Optional.of(red())).draw(frame, 0, 0, 0, 8, 1, 1));
        } finally {
            frame.end();
        }
    }
}
