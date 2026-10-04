package io.github.digitalsmile.gwent.tools.premium.face;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CardFaceTest {

    @Test
    void theArtFillsTheBorderAndTheBorderStaysOnTop() {
        var art = filled(100, 144, Color.RED);
        // a border with an opaque blue frame, one pixel wide, and a transparent window
        var border = new BufferedImage(50, 72, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 72; y++) {
            for (int x = 0; x < 50; x++) {
                boolean edge = x == 0 || y == 0 || x == 49 || y == 71;
                border.setRGB(x, y, edge ? Color.BLUE.getRGB() : 0);
            }
        }
        var face = CardFace.compose(art, border);
        assertEquals(50, face.getWidth());
        assertEquals(72, face.getHeight());
        assertEquals(Color.BLUE.getRGB(), face.getRGB(0, 0));
        assertEquals(Color.RED.getRGB(), face.getRGB(25, 36));
    }

    @Test
    void facesAreLaidOutAtOneHeight() {
        var sheet = CardFace.sideBySide(4, filled(50, 72, Color.RED), filled(100, 144, Color.GREEN));
        assertEquals(72 + 2 * 4, sheet.getHeight());
        assertEquals(4 + 50 + 4 + 50 + 4, sheet.getWidth());
        assertEquals(Color.GREEN.getRGB(), sheet.getRGB(4 + 50 + 4 + 25, 40));
        assertThrows(IllegalArgumentException.class, () -> CardFace.sideBySide(4));
    }

    private static BufferedImage filled(int width, int height, Color color) {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }
}
