package io.github.digitalsmile.tavern.tools.premium.poster;

import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/// The still of a premium card (ADR 0025 decision 3, ADR 0037): the first frame of each baked
/// stream as Goldberry decodes it, saved as a JPEG next to the streams. The game shows it before the
/// loop starts, while the stream is not yet decoded, and when premium animation is off; the loop
/// starts on the same picture, so the swap never jumps.
public final class Poster {

    /// Directory of the posters below the bake output.
    public static final String DIRECTORY = "posters";
    /// JPEG quality: well above the streams' own compression, at a tenth of a PNG's size.
    public static final float QUALITY = 0.92f;

    private Poster() {
    }

    /// `posters/{cardId}-{profile}.jpg`, relative to the bake output (as stored in the manifest).
    public static String fileName(int cardId, StreamProfile profile) {
        return DIRECTORY + "/" + cardId + "-" + profile.cliName() + ".jpg";
    }

    /// Writes `frame` as a JPEG at `file`, through a `.part` file, so an interrupted run leaves no
    /// half-written poster behind. A frame with alpha is flattened onto black first.
    public static void write(BufferedImage frame, Path file) throws IOException {
        var rgb = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = rgb.createGraphics();
        g.drawImage(frame, 0, 0, null);
        g.dispose();
        Files.createDirectories(file.toAbsolutePath().getParent());
        var part = file.resolveSibling(file.getFileName() + ".part");
        var writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (var out = ImageIO.createImageOutputStream(part.toFile())) {
            writer.setOutput(out);
            var param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(QUALITY);
            writer.write(null, new IIOImage(rgb, null, null), param);
        } finally {
            writer.dispose();
        }
        Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
