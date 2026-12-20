package io.github.digitalsmile.tavern.app.card.face;

import dev.goldberry.render.PixelBuffer;
import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.model.PixelFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The digit tint keeps alpha and edges, recolours by luminance, and stays premultiplied.
class DigitTintTest {

    @Test
    void aWhiteDigitTakesTheTintAndKeepsItsAlpha() {
        var buffer = buffer(new int[]{0xFF, 0xFF, 0xFF, 0xFF});
        DigitTint.apply(buffer, 0xFF20C040);
        assertEquals(0x40 * DigitTint.GAIN, unsigned(buffer, 0), 1.5, "blue");
        assertEquals(0xC0 * DigitTint.GAIN, unsigned(buffer, 1), 1.5, "green");
        assertEquals(0x20 * DigitTint.GAIN, unsigned(buffer, 2), 1.5, "red");
        assertEquals(0xFF, unsigned(buffer, 3), "alpha kept");
    }

    @Test
    void anEdgeStaysPremultipliedAndATransparentPixelStaysClear() {
        var buffer = buffer(new int[]{0x80, 0x80, 0x80, 0x80, 0, 0, 0, 0});
        DigitTint.apply(buffer, 0xFFFFFFFF);
        for (int channel = 0; channel < 3; channel++) {
            assertTrue(unsigned(buffer, channel) <= 0x80, "never above its alpha");
        }
        assertEquals(0x80, unsigned(buffer, 3));
        for (int at = 4; at < 8; at++) {
            assertEquals(0, unsigned(buffer, at));
        }
    }

    @Test
    void aDarkPixelStaysDark() {
        var buffer = buffer(new int[]{0, 0, 0, 0xFF});
        DigitTint.apply(buffer, 0xFFFF0000);
        assertEquals(0, unsigned(buffer, 2), "a black outline stays black");
    }

    /// One row of pixels, four bytes each, in BGRA order.
    private static PixelBuffer buffer(int[] bytes) {
        var buffer = PixelBuffer.allocate(new PhysicalSize(bytes.length / 4, 1), PixelFormat.BGRA32_PREMULTIPLIED);
        for (int i = 0; i < bytes.length; i++) {
            buffer.pixels().put(i, (byte) bytes[i]);
        }
        return buffer;
    }

    private static int unsigned(PixelBuffer buffer, int at) {
        return buffer.pixels().get(at) & 0xFF;
    }
}
