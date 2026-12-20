package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.GpuBuffer;
import dev.goldberry.gpu.GpuDevice;

import java.util.Objects;

/// A vertex buffer of `stride`-byte elements that grows as a frame needs more of them: to the
/// smallest power of two that holds them ([#capacity(int, int)]), at least `minimum`, so a growing
/// table reallocates rarely. Its buffers belong to a [GpuOwner]: a grown one is released there and
/// the new one owned after everything else, and the owner's close closes the last one.
final class GrowableVertexBuffer {

    private final GpuDevice device;
    private final GpuOwner owner;
    private final int stride;
    private final int minimum;
    private GpuBuffer buffer;
    private int capacity;

    /// @param owner   owns its buffers
    /// @param stride  the bytes of one element
    /// @param minimum the fewest elements it makes room for
    GrowableVertexBuffer(GpuDevice device, GpuOwner owner, int stride, int minimum) {
        if (stride <= 0 || minimum <= 0) {
            throw new IllegalArgumentException("stride " + stride + " and minimum " + minimum + " must be positive");
        }
        this.device = Objects.requireNonNull(device, "device");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.stride = stride;
        this.minimum = minimum;
    }

    /// The buffer, made the first time, or remade when `count` elements do not fit or the owner closed
    /// it: the old one released, then a new one for [#capacity(int, int)] elements owned.
    GpuBuffer holding(int count) {
        if (buffer == null || buffer.isClosed() || count > capacity) {
            owner.release(buffer);
            capacity = capacity(count, minimum);
            buffer = owner.own(device.createBuffer(BufferUsage.VERTEX, capacity * stride));
        }
        return buffer;
    }

    /// The buffer [#holding] last made, or `null` before.
    GpuBuffer buffer() {
        return buffer;
    }

    /// Room for `count` elements: the smallest power of two at least `count` (2 for 1), and at least
    /// `minimum`.
    static int capacity(int count, int minimum) {
        return Math.max(minimum, Integer.highestOneBit(Math.max(1, count - 1)) << 1);
    }
}
