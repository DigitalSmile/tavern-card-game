package io.github.digitalsmile.tavern.tools.premium.align;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LumaImageTest {

    @Test
    void lumaWeightsTheChannelsAsRec601() {
        var image = new BufferedImage(2, 1, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, new Color(255, 0, 0).getRGB());
        image.setRGB(1, 0, new Color(0, 0, 255).getRGB());
        var luma = LumaImage.of(image, 2, 1);
        assertEquals(0.299f * 255, luma.at(0, 0), 0.01);
        assertEquals(0.114f * 255, luma.at(1, 0), 0.01);
    }

    @Test
    void theGradientMarksAVerticalEdge() {
        var pixels = new float[5 * 3];
        for (int y = 0; y < 3; y++) {
            for (int x = 3; x < 5; x++) {
                pixels[y * 5 + x] = 100;
            }
        }
        var gradient = new LumaImage(5, 3, pixels).gradient();
        assertEquals(0, gradient.at(1, 1));
        assertEquals(100, gradient.at(2, 1), 1e-4, "central difference across the edge");
        assertEquals(100, gradient.at(3, 1), 1e-4);
        assertEquals(0, gradient.at(0, 1), "the border stays 0");
    }

    @Test
    void sizeAndPixelsMustAgree() {
        assertThrows(IllegalArgumentException.class, () -> new LumaImage(2, 2, new float[3]));
    }
}
