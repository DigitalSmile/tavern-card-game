package io.github.digitalsmile.gwent.render.video;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.media.codec.PixelFormat;
import dev.goldberry.media.codec.VideoFrame;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.media.picture.VideoPlanes;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The video slots on a real device (ADR 0072, ADR 0108), through Goldberry's `OffscreenGpu`: a
/// picture's planes converted into its slot, a layer of the array, by Goldberry's `PictureRenderer`,
/// the layer's mips filled, the other layers left alone, an unchanged picture not drawn again.
/// Skipped where no GPU device can be made.
@Tag("gpu")
class VideoSlotsGpuTest {

    private static OffscreenGpu gpu;

    @BeforeAll
    static void open() {
        try {
            gpu = OffscreenGpu.open();
        } catch (IllegalStateException | UnsatisfiedLinkError e) {
            gpu = null;
        }
    }

    @AfterAll
    static void close() {
        if (gpu != null) {
            gpu.close();
        }
    }

    @Test
    void aPictureIsConvertedIntoItsSlotWithItsMips() {
        assumeTrue(gpu != null, "no GPU device");
        var device = gpu.device();
        try (var slots = new VideoSlots(device, 2)) {
            assertEquals(2, slots.layers());
            var red = i420(16, 16, 81, 90, 240);
            int slot;
            int[] full;
            int[] small;
            int[] other;
            try (var frame = device.beginFrame()) {
                slots.update(frame, Map.of(7L, red), 1.0);
                slot = slots.slotOf(7);
                assertNotEquals(SlotTable.NONE, slot);
                var texture = slots.texture();
                var top = frame.readback(texture.layer(slot));
                var mip = frame.readback(texture.view(4, slot));
                var untouched = frame.readback(texture.layer(1 - slot));
                frame.submit();
                full = bgra(top.await(), VideoSlots.WIDTH / 2, VideoSlots.HEIGHT / 2, VideoSlots.WIDTH);
                small = bgra(mip.await(), 0, 0, texture.spec().levelWidth(4));
                other = bgra(untouched.await(), VideoSlots.WIDTH / 2, VideoSlots.HEIGHT / 2, VideoSlots.WIDTH);
            }
            assertEquals(1, slots.pictures());
            assertTrue(full[2] > 220 && full[1] < 40 && full[0] < 40, "red: " + List.of(full[0], full[1], full[2]));
            assertTrue(small[2] > 220 && small[1] < 40, "its mip is red too: " + List.of(small[0], small[1], small[2]));
            assertTrue(other[0] < 10 && other[1] < 10 && other[2] < 10, "the other layer stays black: "
                    + List.of(other[0], other[1], other[2]));
            try (var frame = device.beginFrame()) {
                slots.update(frame, Map.of(7L, red), 1.1);
                frame.submit();
            }
            assertEquals(0, slots.pictures(), "the same picture is not drawn again");
            assertEquals(slot, slots.slotOf(7));
        }
    }

    /// A flat I420 picture, BT.601 limited range.
    private static Picture i420(int width, int height, int y, int u, int v) {
        var luma = plane(width * height, y);
        var cb = plane(width * height / 4, u);
        var cr = plane(width * height / 4, v);
        return new VideoPlanes(PixelFormat.I420, width, height, List.of(luma, cb, cr),
                List.of(width, width / 2, width / 2), VideoFrame.ColorMatrix.BT601, false, 0);
    }

    private static ByteBuffer plane(int bytes, int value) {
        var plane = ByteBuffer.allocateDirect(bytes);
        while (plane.hasRemaining()) {
            plane.put((byte) value);
        }
        return plane.flip();
    }

    /// The B, G, R of the pixel at (x, y) of BGRA rows `width` pixels wide.
    private static int[] bgra(ByteBuffer pixels, int x, int y, int width) {
        int at = (y * width + x) * 4;
        return new int[]{Byte.toUnsignedInt(pixels.get(at)), Byte.toUnsignedInt(pixels.get(at + 1)),
                Byte.toUnsignedInt(pixels.get(at + 2))};
    }
}
