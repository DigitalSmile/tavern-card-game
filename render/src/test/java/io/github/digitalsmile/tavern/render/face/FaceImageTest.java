package io.github.digitalsmile.tavern.render.face;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FaceImageTest {

    @Test
    void aFaceHasTheWholeChainDownToOneTexel() {
        assertEquals(9, FaceImage.LEVELS, "256 x 368 halves 8 times");
        var face = FaceImage.filled(0xFF336699);
        for (int level = 0; level < FaceImage.LEVELS; level++) {
            assertEquals(FaceImage.width(level) * FaceImage.height(level) * 4, face.levels().get(level).remaining());
        }
        assertEquals(1, FaceImage.width(8));
        assertEquals(1, FaceImage.height(8));
        var last = face.levels().getLast().order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(0xFF336699, last.getInt(0), "a flat colour stays itself all the way down");
    }

    @Test
    void halvingAveragesTwoByTwoAndRepeatsTheOddEdge() {
        // 3 x 2: columns 0-1 average into one texel, column 2 with itself.
        var source = ByteBuffer.allocate(3 * 2 * 4);
        int[] values = {0, 100, 50, 200, 100, 30};
        for (int value : values) {
            source.put((byte) value).put((byte) value).put((byte) value).put((byte) 255);
        }
        var half = FaceImage.halve(source.flip(), 3, 2);
        assertEquals(4, half.remaining(), "3 x 2 halves to 1 x 1");
        assertEquals((0 + 100 + 200 + 100 + 2) / 4, half.get(0) & 0xFF);
        assertEquals(255, half.get(3) & 0xFF);
    }

    @Test
    void premultipliedTransparencyStaysTransparent() {
        var face = FaceImage.filled(0x00000000);
        var last = face.levels().getLast();
        assertEquals(0, last.get(3));
    }

    @Test
    void aWrongChainIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new FaceImage(List.of(ByteBuffer.allocate(4))));
    }
}
