package io.github.digitalsmile.gwent.render.gpu;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FrameCaptureTest {

    @Test
    void framesCountFromOne() {
        assertThrows(IllegalArgumentException.class, () -> new FrameCapture(0, _ -> {
        }));
        var capture = new FrameCapture(1, _ -> {
        });
        assertFalse(capture.isDone());
        // Nothing recorded: collecting and closing do nothing.
        capture.collect();
        capture.close();
        assertFalse(capture.isDone());
    }

    @Test
    void aPictureIsTightBgra() {
        assertThrows(IllegalArgumentException.class, () -> new FrameCapture.Picture(2, 2, ByteBuffer.allocate(15)));
        var bytes = ByteBuffer.wrap(new byte[] {1, 2, 3, 4, 10, 20, 30, 40});
        var picture = new FrameCapture.Picture(2, 1, bytes);
        assertEquals(0x04030201, picture.argb(0, 0));
        assertEquals(0x281E140A, picture.argb(1, 0));
    }

    @Test
    void concatenatesUniforms() {
        float[] joined = BoardRenderer.concat(new float[] {1, 2}, 3, 4);
        assertEquals(4, joined.length);
        assertEquals(4, joined[3]);
    }
}
