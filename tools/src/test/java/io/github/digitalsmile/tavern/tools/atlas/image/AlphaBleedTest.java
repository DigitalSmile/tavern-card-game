package io.github.digitalsmile.tavern.tools.atlas.image;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.tools.atlas.Pictures;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AlphaBleedTest {

    @Test
    void transparentNeighboursTakeTheColourButStayTransparent() {
        var pixels = Pictures.with(5, 1, Pictures.RED, new Rect(0, 0, 1, 1));
        AlphaBleed.apply(pixels, 2);
        assertEquals(0x00ff0000, pixels.get(1, 0));
        assertEquals(0x00ff0000, pixels.get(2, 0), "the second pass reaches one further");
        assertEquals(0, pixels.get(3, 0), "beyond the passes nothing changes");
        assertEquals(Pictures.RED, pixels.get(0, 0), "visible pixels keep their colour");
    }

    @Test
    void aPixelBetweenTwoColoursTakesTheirMean() {
        var pixels = Pictures.with(3, 1, Pictures.RED, new Rect(0, 0, 1, 1));
        pixels.set(2, 0, Pictures.BLUE);
        AlphaBleed.apply(pixels, 1);
        assertEquals(0x007f007f, pixels.get(1, 0));
    }

    @Test
    void stopsEarlyWhenNothingIsLeft() {
        var pixels = Pixels.blank(3, 3);
        AlphaBleed.apply(pixels, 100);
        assertEquals(0, pixels.get(1, 1), "a fully transparent picture has no colour to spread");
    }
}
