package io.github.digitalsmile.tavern.render.board.art;

import dev.goldberry.image.Image;
import dev.goldberry.render.PixelBuffer;
import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.model.PixelFormat;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoardPictureTest {

    @Test
    void anImagesPixelsAreTakenInOrder() {
        var picture = BoardPicture.of(Image.ofArgb(2, 2, new int[]{0xFF102030, 0xFF405060, 0xFF708090, 0xFFA0B0C0}));
        assertEquals(2, picture.width());
        assertEquals(16, picture.texels().remaining());
        assertEquals(0xFF102030, picture.argb(0, 0));
        assertEquals(0xFF405060, picture.argb(1, 0));
        assertEquals(0xFFA0B0C0, picture.argb(1, 1));
    }

    @Test
    void paddedRowsArePackedTight() {
        int stride = 16;
        var bytes = ByteBuffer.allocate(stride * 2).order(ByteOrder.nativeOrder());
        // Two texels a row, BGRA, then eight bytes of padding.
        bytes.put(0, new byte[]{1, 2, 3, (byte) 255, 4, 5, 6, (byte) 255});
        bytes.put(stride, new byte[]{7, 8, 9, (byte) 255, 10, 11, 12, (byte) 255});
        var image = Image.of(new PixelBuffer(new PhysicalSize(2, 2), PixelFormat.BGRA32_PREMULTIPLIED, stride, bytes));
        var picture = BoardPicture.of(image);
        assertEquals(16, picture.texels().remaining());
        assertEquals(0xFF030201, picture.argb(0, 0));
        assertEquals(0xFF0C0B0A, picture.argb(1, 1));
    }

    @Test
    void aFilledPictureHasItsColourEverywhere() {
        var picture = BoardPicture.filled(3, 2, 0xFF336699);
        assertEquals(0xFF336699, picture.argb(2, 1));
    }

    @Test
    void theTexelsMustFitTheSize() {
        assertThrows(IllegalArgumentException.class, () -> new BoardPicture(2, 2, ByteBuffer.allocate(12)));
        assertThrows(IllegalArgumentException.class, () -> new BoardPicture(0, 2, ByteBuffer.allocate(0)));
    }
}
