package io.github.digitalsmile.tavern.tools.palette.measure;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RegionSamplerTest {

    @Test
    void readsEveryRegionInOrderWithoutAlpha() {
        var image = new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xFF112233);
        image.setRGB(1, 0, 0x80445566);
        image.setRGB(3, 1, 0xFFABCDEF);
        assertArrayEquals(new int[]{0x112233, 0x445566, 0xABCDEF},
                RegionSampler.pixels(image, List.of(new Rect(0, 0, 2, 1), new Rect(3, 1, 1, 1))));
    }

    @Test
    void rejectsRegionsOutsideThePictureOrEmpty() {
        var image = new BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB);
        assertThrows(IllegalArgumentException.class, () -> RegionSampler.pixels(image, List.of(new Rect(3, 0, 2, 1))));
        assertThrows(IllegalArgumentException.class, () -> RegionSampler.pixels(image, List.of(new Rect(0, 0, 0, 1))));
    }
}
