package io.github.digitalsmile.gwent.app.spike;

import io.github.digitalsmile.gwent.render.gpu.FrameCapture;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/// Writes a captured scene as a PNG. The scene is opaque, so its premultiplied colour is its colour.
public final class PngFile {

    private PngFile() {
    }

    /// The picture as an image, alpha dropped.
    public static BufferedImage image(FrameCapture.Picture picture) {
        var image = new BufferedImage(picture.width(), picture.height(), BufferedImage.TYPE_INT_RGB);
        for (var y = 0; y < picture.height(); y++) {
            for (var x = 0; x < picture.width(); x++) {
                image.setRGB(x, y, picture.argb(x, y) & 0xFFFFFF);
            }
        }
        return image;
    }

    /// Writes `picture` to `file`, making its directory.
    ///
    /// @throws UncheckedIOException when it cannot be written
    public static void write(Path file, FrameCapture.Picture picture) {
        try {
            var parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (!ImageIO.write(image(picture), "png", file.toFile())) {
                throw new IOException("no PNG writer");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("cannot write " + file, e);
        }
    }
}
