package io.github.digitalsmile.tavern.tools.atlas.image;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.tools.atlas.Pictures;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PixelsTest {

    @Test
    void alphaBoundsHoldEveryVisiblePixel() {
        var pixels = Pictures.with(20, 10, Pictures.RED, new Rect(3, 2, 4, 1), new Rect(12, 7, 1, 2));
        assertEquals(Optional.of(new Rect(3, 2, 10, 7)), pixels.alphaBounds());
        assertEquals(Optional.empty(), Pixels.blank(5, 5).alphaBounds());
    }

    @Test
    void cropCopiesThePart() {
        var pixels = Pictures.with(8, 8, Pictures.RED, new Rect(2, 3, 1, 1));
        var part = pixels.crop(new Rect(2, 3, 3, 2));
        assertEquals(3, part.width());
        assertEquals(Pictures.RED, part.get(0, 0));
        assertEquals(0, part.get(1, 0));
        assertThrows(IllegalArgumentException.class, () -> pixels.crop(new Rect(6, 6, 3, 3)));
    }

    @Test
    void blitRepeatsTheEdgesIntoTheGutter() {
        var sprite = Pictures.with(2, 2, Pictures.RED, new Rect(0, 0, 1, 2));
        sprite.set(1, 0, Pictures.GREEN);
        sprite.set(1, 1, Pictures.BLUE);
        var page = Pixels.blank(6, 6);
        page.blit(sprite, 2, 2, 2);
        assertEquals(Pictures.RED, page.get(0, 0), "corner repeats the corner pixel");
        assertEquals(Pictures.RED, page.get(1, 3), "left edge repeats");
        assertEquals(Pictures.GREEN, page.get(5, 0), "top-right corner");
        assertEquals(Pictures.BLUE, page.get(5, 5), "bottom-right corner");
        assertEquals(Pictures.GREEN, page.get(3, 2), "the sprite itself");
    }

    @Test
    void largestTransparentRectIsTheWindowOfAFrame() {
        var frame = Pictures.frame(30, 40, 3, Pictures.RED);
        assertEquals(Optional.of(new Rect(3, 3, 24, 34)), frame.largestTransparentRect());
        assertEquals(Optional.of(new Rect(0, 0, 4, 4)), Pixels.blank(4, 4).largestTransparentRect());
        assertEquals(Optional.empty(), Pictures.with(3, 3, Pictures.RED, new Rect(0, 0, 3, 3)).largestTransparentRect());
    }

    @Test
    void largestTransparentRectPrefersAreaOverLength() {
        // A 1×9 transparent column against a 4×4 transparent block.
        var pixels = Pictures.with(9, 9, Pictures.RED, new Rect(0, 0, 9, 9));
        for (int y = 0; y < 9; y++) {
            pixels.set(0, y, 0);
        }
        for (int y = 2; y < 6; y++) {
            for (int x = 4; x < 8; x++) {
                pixels.set(x, y, 0);
            }
        }
        assertEquals(Optional.of(new Rect(4, 2, 4, 4)), pixels.largestTransparentRect());
    }

    @Test
    void readsPalettedPicturesAsArgb() {
        var palette = new IndexColorModel(8, 2, new byte[]{0, (byte) 255}, new byte[]{0, 0}, new byte[]{0, 0},
                new byte[]{0, (byte) 255});
        var image = new BufferedImage(2, 1, BufferedImage.TYPE_BYTE_INDEXED, palette);
        image.getRaster().setSample(1, 0, 0, 1);
        var pixels = Pixels.of(image);
        assertEquals(0, Pixels.alpha(pixels.get(0, 0)));
        assertEquals(Pictures.RED, pixels.get(1, 0));
        assertEquals(Pictures.RED, pixels.toImage().getRGB(1, 0));
    }
}
