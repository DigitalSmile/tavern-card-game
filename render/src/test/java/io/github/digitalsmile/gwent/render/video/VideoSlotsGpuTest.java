package io.github.digitalsmile.gwent.render.video;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.gpu.video.ColorMatrix;
import dev.goldberry.gpu.video.PlaneLayout;
import dev.goldberry.gpu.video.VideoImage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The video slots on a real device (ADR 0072), through Goldberry's `OffscreenGpu`: a picture's
/// planes converted into its slot by Goldberry's `VideoLayer`, the slot's mips filled, an unchanged
/// picture not drawn again. Skipped where no GPU device can be made.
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
            var red = i420(16, 16, 81, 90, 240);
            int slot;
            int[] full;
            int[] small;
            try (var frame = device.beginFrame()) {
                slots.update(frame, Map.of(7L, red), 1.0);
                slot = slots.slotOf(7);
                assertNotEquals(SlotTable.NONE, slot);
                var texture = slots.texture(slot);
                var top = frame.readback(texture);
                var mip = frame.readback(texture.view(4, 0));
                frame.submit();
                full = bgra(top.await(), VideoSlots.WIDTH / 2, VideoSlots.HEIGHT / 2, VideoSlots.WIDTH);
                small = bgra(mip.await(), 0, 0, texture.spec().levelWidth(4));
            }
            assertEquals(1, slots.pictures());
            assertTrue(full[2] > 220 && full[1] < 40 && full[0] < 40, "red: " + List.of(full[0], full[1], full[2]));
            assertTrue(small[2] > 220 && small[1] < 40, "its mip is red too: " + List.of(small[0], small[1], small[2]));
            try (var frame = device.beginFrame()) {
                slots.update(frame, Map.of(7L, red), 1.1);
                frame.submit();
            }
            assertEquals(0, slots.pictures(), "the same picture is not drawn again");
            assertEquals(slot, slots.slotOf(7));
        }
    }

    /// A flat I420 picture, BT.601 limited range.
    private static VideoImage i420(int width, int height, int y, int u, int v) {
        var luma = plane(width * height, y);
        var cb = plane(width * height / 4, u);
        var cr = plane(width * height / 4, v);
        return new VideoImage.Planes(PlaneLayout.I420, width, height, List.of(luma, cb, cr),
                List.of(width, width / 2, width / 2), ColorMatrix.BT601, false);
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
