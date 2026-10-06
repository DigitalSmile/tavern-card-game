package io.github.digitalsmile.gwent.render.card;

import io.github.digitalsmile.gwent.render.math.Mat4;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CardInstanceTest {

    private static final CardLook GOLD_RED = new CardLook(0xFF8000, true, 7);

    @Test
    void packsStrideBytesPerInstanceInOrder() {
        var first = new CardInstance(Mat4.translation(1, 2, 3), GOLD_RED, 1, 0);
        var second = new CardInstance(Mat4.identity(), new CardLook(0x000000, false, 70_000), 0, 0.5f);
        var packed = CardInstance.pack(List.of(first, second));
        assertEquals(2 * CardInstance.STRIDE, packed.remaining());

        float[] rows = {1, 0, 0, 1, 0, 1, 0, 2, 0, 0, 1, 3};
        for (var value : rows) {
            assertEquals(value, packed.getFloat());
        }
        assertEquals(1f, packed.getFloat());
        assertEquals(0x80 / 255f, packed.getFloat());
        assertEquals(0f, packed.getFloat());
        assertEquals(1f, packed.getFloat(), "gold");
        assertEquals(1f, packed.getFloat(), "hover");
        assertEquals(0f, packed.getFloat(), "selected");
        assertEquals(0f, packed.getFloat());
        assertEquals(7f, packed.getFloat(), "seed");

        packed.position(CardInstance.STRIDE + 48 + 12);
        assertEquals(0f, packed.getFloat(), "bronze");
        packed.position(CardInstance.STRIDE + 64 + 4);
        assertEquals(0.5f, packed.getFloat(), "selected");
        packed.position(CardInstance.STRIDE + 64 + 12);
        assertEquals(70_000 & 0xFFFF, packed.getFloat(), "the seed is kept exact in a float");
    }

    @Test
    void theMarkGoesIntoTheThirdParameter() {
        var marked = new CardInstance(Mat4.identity(), GOLD_RED, 0, 0, 1);
        var packed = CardInstance.pack(List.of(marked));
        packed.position(64 + 8);
        assertEquals(1f, packed.getFloat(), "mark");
        assertEquals(0f, new CardInstance(Mat4.identity(), GOLD_RED, 1, 1).mark(), "unmarked by default");
    }

    @Test
    void putWritesExactlyTheStride() {
        var out = ByteBuffer.allocate(200);
        new CardInstance(Mat4.identity(), GOLD_RED, 0, 0).put(out);
        assertEquals(CardInstance.STRIDE, out.position());
    }

    @Test
    void anEmptyListPacksToNothing() {
        assertEquals(0, CardInstance.pack(List.of()).remaining());
    }

    @Test
    void aLookIsRgb() {
        assertThrows(IllegalArgumentException.class, () -> new CardLook(0x1000000, false, 0));
        var look = new CardLook(0x336699, false, 0);
        assertEquals(0x33 / 255f, look.red());
        assertEquals(0x66 / 255f, look.green());
        assertEquals(0x99 / 255f, look.blue());
    }
}
