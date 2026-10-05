package io.github.digitalsmile.gwent.app.spike;

import io.github.digitalsmile.gwent.render.gpu.FrameCapture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PngFileTest {

    /// Two pixels, BGRA: pure red, then a grey.
    private static FrameCapture.Picture picture() {
        var bytes = ByteBuffer.wrap(new byte[] {0, 0, (byte) 255, (byte) 255, 0x40, 0x40, 0x40, (byte) 255});
        return new FrameCapture.Picture(2, 1, bytes);
    }

    @Test
    void writesTheColoursTheGpuReadBack(@TempDir Path directory) throws IOException {
        var file = directory.resolve("nested/board.png");
        PngFile.write(file, picture());
        var image = ImageIO.read(file.toFile());
        assertEquals(2, image.getWidth());
        assertEquals(0xFF0000, image.getRGB(0, 0) & 0xFFFFFF);
        assertEquals(0x404040, image.getRGB(1, 0) & 0xFFFFFF);
    }
}
