package io.github.digitalsmile.tavern.tools.atlas;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.tools.atlas.image.Pixels;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/// Synthetic pictures for the atlas tests.
public final class Pictures {

    public static final int RED = 0xffff0000;
    public static final int GREEN = 0xff00ff00;
    public static final int BLUE = 0xff0000ff;

    private Pictures() {
    }

    /// A transparent picture with `rects` filled in `argb`.
    public static Pixels with(int width, int height, int argb, Rect... rects) {
        var pixels = Pixels.blank(width, height);
        for (var rect : rects) {
            for (int y = rect.y(); y < rect.bottom(); y++) {
                for (int x = rect.x(); x < rect.right(); x++) {
                    pixels.set(x, y, argb);
                }
            }
        }
        return pixels;
    }

    /// A frame `thickness` wide around a transparent window.
    public static Pixels frame(int width, int height, int thickness, int argb) {
        return with(width, height, argb,
                new Rect(0, 0, width, thickness),
                new Rect(0, height - thickness, width, thickness),
                new Rect(0, 0, thickness, height),
                new Rect(width - thickness, 0, thickness, height));
    }

    public static void write(Pixels pixels, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        ImageIO.write(pixels.toImage(), "png", file.toFile());
    }
}
