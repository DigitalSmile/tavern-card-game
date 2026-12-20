package io.github.digitalsmile.tavern.tools.premium.poster;

import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PosterTest {

    @Test
    void namesFollowTheStreams() {
        assertEquals("posters/112101-board.jpg", Poster.fileName(112101, StreamProfile.BOARD));
        assertEquals("posters/112101-inspect.jpg", Poster.fileName(112101, StreamProfile.INSPECT));
    }

    @Test
    void writesAJpegOfTheFrameWithoutLeavingAPartFile(@TempDir Path dir) throws IOException {
        var frame = new BufferedImage(270, 388, BufferedImage.TYPE_INT_ARGB);
        var g = frame.createGraphics();
        g.setColor(new Color(200, 40, 40));
        g.fillRect(0, 0, 135, 388);
        g.dispose();
        var file = dir.resolve("posters").resolve("1-board.jpg");
        Poster.write(frame, file);
        var image = ImageIO.read(file.toFile());
        assertEquals(270, image.getWidth());
        assertEquals(388, image.getHeight());
        var left = new Color(image.getRGB(60, 200));
        assertTrue(Math.abs(left.getRed() - 200) < 8 && left.getGreen() < 50, "the colour survives: " + left);
        var right = new Color(image.getRGB(260, 200));
        assertTrue(right.getRed() < 8 && right.getGreen() < 8 && right.getBlue() < 8, "transparent becomes black: " + right);
        assertFalse(Files.exists(dir.resolve("posters").resolve("1-board.jpg.part")));
    }
}
