package io.github.digitalsmile.tavern.tools.common;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/// The tools' pictures: PNG files written through a `.part` file, so an interrupted bake leaves no
/// half-written page, and pictures read in any format ImageIO reads (PNG, JPEG).
public final class PngFiles {

    private PngFiles() {
    }

    public static void write(BufferedImage image, Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        var part = file.resolveSibling(file.getFileName() + ".part");
        if (!ImageIO.write(image, "png", part.toFile())) {
            throw new IOException("no PNG writer");
        }
        Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /// @throws IOException when `file` cannot be read or holds no picture ImageIO reads
    public static BufferedImage read(Path file) throws IOException {
        var image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("not a picture: " + file);
        }
        return image;
    }
}
