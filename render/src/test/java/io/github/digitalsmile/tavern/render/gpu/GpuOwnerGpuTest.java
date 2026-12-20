package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.offscreen.OffscreenGpu;
import io.github.digitalsmile.tavern.render.fixture.GpuTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A [GpuOwner] and a [GrowableVertexBuffer] on a real device: what is owned is closed with the
/// owner, what is released at once; the buffer grows to its power of two, the old one closed, and is
/// made again once the owner has closed it. Skipped where no GPU device can be made.
@GpuTest
class GpuOwnerGpuTest {

    private static final int STRIDE = 16;
    private final OffscreenGpu gpu;

    GpuOwnerGpuTest(OffscreenGpu gpu) {
        this.gpu = gpu;
    }

    @Test
    void theOwnerClosesWhatItOwnsAndAReleasedResourceAtOnce() {
        var device = gpu.device();
        var owner = new GpuOwner();
        var buffer = owner.own(device.createBuffer(BufferUsage.VERTEX, 64));
        var sampler = owner.own(device.createSampler(SamplerSpec.linear()));
        owner.release(buffer);
        owner.release(null);
        assertTrue(buffer.isClosed());
        assertFalse(sampler.isClosed());
        owner.close();
        assertTrue(sampler.isClosed());
        owner.close();
    }

    @Test
    void theBufferGrowsToItsPowerOfTwoAndTheOldOneIsClosed() {
        var device = gpu.device();
        var owner = new GpuOwner();
        var growing = new GrowableVertexBuffer(device, owner, STRIDE, 32);
        assertNull(growing.buffer());
        var first = growing.holding(1);
        assertEquals(32 * STRIDE, first.size());
        assertSame(first, growing.holding(32), "32 fit");
        var grown = growing.holding(33);
        assertNotSame(first, grown);
        assertTrue(first.isClosed(), "the old one let go");
        assertEquals(64 * STRIDE, grown.size());
        assertSame(grown, growing.buffer());
        owner.close();
        assertTrue(grown.isClosed(), "closed with its owner");
        var again = growing.holding(5);
        assertFalse(again.isClosed(), "made again after the owner closed");
        assertEquals(32 * STRIDE, again.size());
        owner.close();
        assertTrue(again.isClosed());
    }
}
