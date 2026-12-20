package io.github.digitalsmile.tavern.tools.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PngFilesTest {

    @TempDir
    Path dir;

    @Test
    void aPictureWrittenReadsBackAndLeavesNoPartFile() throws IOException {
        var image = new BufferedImage(3, 2, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(1, 1, 0x80ff2040);
        var file = dir.resolve("pages").resolve("page-0.png");

        PngFiles.write(image, file);

        var read = PngFiles.read(file);
        assertEquals(3, read.getWidth());
        assertEquals(2, read.getHeight());
        assertEquals(0x80ff2040, read.getRGB(1, 1));
        assertFalse(Files.exists(file.resolveSibling("page-0.png.part")));
    }

    @Test
    void aFileWithoutAPictureIsRefused() throws IOException {
        var file = Files.writeString(dir.resolve("notes.png"), "not a picture");

        var error = assertThrows(IOException.class, () -> PngFiles.read(file));
        assertEquals("not a picture: " + file, error.getMessage());
    }
}
