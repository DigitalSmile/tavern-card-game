package io.github.digitalsmile.tavern.tools.premium.art;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceholderArtTest {

    @Test
    void aCardBackAtAnotherSizeIsAPlaceholder() {
        var back = picture(1024, 1533, 3);
        var placeholders = PlaceholderArt.of(List.of(picture(1024, 1533, 1), back));
        assertTrue(placeholders.matches(scaled(back, 992, 1424)), "the art is the card back, resized and recompressed");
    }

    @Test
    void realArtIsNot() {
        var placeholders = PlaceholderArt.of(List.of(picture(1024, 1533, 1), picture(1024, 1533, 2)));
        assertFalse(placeholders.matches(picture(992, 1424, 9)));
        assertTrue(placeholders.difference(picture(992, 1424, 9)) > PlaceholderArt.MAX_DIFFERENCE);
    }

    @Test
    void withoutCardBacksNothingIsAPlaceholder(@TempDir Path dir) throws IOException {
        var none = PlaceholderArt.load(dir.resolve("absent"));
        assertEquals(0, none.cardBacks());
        assertFalse(none.matches(picture(992, 1424, 1)));
    }

    @Test
    void loadsThePngsOfADirectory(@TempDir Path dir) throws IOException {
        ImageIO.write(picture(64, 96, 1), "png", dir.resolve("monster.png").toFile());
        ImageIO.write(picture(64, 96, 2), "png", dir.resolve("nilfgaard.png").toFile());
        Files.writeString(dir.resolve("notes.txt"), "not a card back");
        assertEquals(2, PlaceholderArt.load(dir).cardBacks());
        Files.writeString(dir.resolve("broken.png"), "not a picture");
        assertThrows(IOException.class, () -> PlaceholderArt.load(dir));
    }

    @Test
    void theThumbnailAveragesBoxes() {
        var image = new BufferedImage(64, 92, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 32, 92);
        g.dispose();
        var grey = PlaceholderArt.thumbnail(image);
        assertEquals(PlaceholderArt.WIDTH * PlaceholderArt.HEIGHT, grey.length);
        assertEquals(255, grey[0], 0.01);
        assertEquals(0, grey[PlaceholderArt.WIDTH - 1], 0.01);
    }

    /// Big blurry blobs, like a painting at thumbnail size.
    private static BufferedImage picture(int width, int height, long seed) {
        var random = new Random(seed);
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        for (int i = 0; i < 40; i++) {
            g.setColor(new Color(random.nextInt(0x1000000)));
            int w = width / 8 + random.nextInt(width / 2);
            int h = height / 8 + random.nextInt(height / 2);
            g.fillRect(random.nextInt(width) - w / 2, random.nextInt(height) - h / 2, w, h);
        }
        g.dispose();
        return image;
    }

    private static BufferedImage scaled(BufferedImage source, int width, int height) {
        var out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = out.createGraphics();
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return out;
    }
}
