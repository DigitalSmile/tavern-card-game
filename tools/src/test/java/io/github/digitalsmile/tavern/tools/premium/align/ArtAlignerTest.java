package io.github.digitalsmile.tavern.tools.premium.align;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArtAlignerTest {

    private static final int ART_WIDTH = 496;
    private static final int ART_HEIGHT = 712;

    private final ArtAligner aligner = new ArtAligner();

    @Test
    void findsAVideoThatZoomsIntoTheArt() {
        // given: the "video" shows the art's rectangle (40, 60, 430 wide) at 270×388
        var art = shapes(1, ART_WIDTH, ART_HEIGHT);
        var frame = crop(art, 40, 60, 430, 618, 270, 388);
        // when
        var alignment = aligner.align(art, List.of(frame));
        // then
        assertEquals(40, alignment.x(), 6);
        assertEquals(60, alignment.y(), 6);
        assertEquals(430, alignment.width(), 6);
        assertTrue(alignment.trusted(), "score " + alignment.score());
    }

    @Test
    void findsAVideoThatShowsMoreThanTheArt() {
        // the video's frame reaches 30 px past the art's left and top edges
        var wide = shapes(2, ART_WIDTH + 60, ART_HEIGHT + 86);
        var art = crop(wide, 30, 43, ART_WIDTH, ART_HEIGHT, ART_WIDTH, ART_HEIGHT);
        var frame = crop(wide, 0, 0, ART_WIDTH + 60, ART_HEIGHT + 86, 270, 388);
        var alignment = aligner.align(art, List.of(frame));
        assertEquals(-30, alignment.x(), 6);
        assertEquals(-43, alignment.y(), 6);
        assertEquals(ART_WIDTH + 60, alignment.width(), 8);
    }

    @Test
    void theBestOfSeveralFramesCounts() {
        var art = shapes(3, ART_WIDTH, ART_HEIGHT);
        var unrelated = shapes(99, 270, 388);
        var matching = crop(art, 20, 30, 450, 647, 270, 388);
        var alignment = aligner.align(art, List.of(unrelated, matching));
        assertEquals(20, alignment.x(), 6);
        assertTrue(alignment.trusted());
    }

    @Test
    void anUnrelatedPictureIsNotTrusted() {
        var alignment = aligner.align(shapes(4, ART_WIDTH, ART_HEIGHT), List.of(shapes(5, 270, 388)));
        assertFalse(alignment.trusted(), "score " + alignment.score());
    }

    @Test
    void needsFrames() {
        assertThrows(IllegalArgumentException.class, () -> aligner.align(shapes(6, 100, 144), List.of()));
    }

    /// A deterministic picture of soft-edged shapes: structure at every scale, as painted art has.
    static BufferedImage shapes(long seed, int width, int height) {
        var random = new Random(seed);
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(random.nextInt(0x1000000)));
            g.fillRect(0, 0, width, height);
            for (int i = 0; i < 60; i++) {
                g.setColor(new Color(random.nextInt(0x1000000)));
                int w = 10 + random.nextInt(width / 3);
                int h = 10 + random.nextInt(height / 3);
                g.fillOval(random.nextInt(width) - w / 2, random.nextInt(height) - h / 2, w, h);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /// `source`'s rectangle scaled to `outWidth × outHeight`.
    static BufferedImage crop(BufferedImage source, int x, int y, int width, int height, int outWidth, int outHeight) {
        var out = new BufferedImage(outWidth, outHeight, BufferedImage.TYPE_INT_RGB);
        var g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, outWidth, outHeight, x, y, x + width, y + height, null);
        } finally {
            g.dispose();
        }
        return out;
    }
}
