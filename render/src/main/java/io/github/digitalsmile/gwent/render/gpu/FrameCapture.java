package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.Readback;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.function.Consumer;

/// One picture of the scene, read back from the GPU: frame `frame`'s colour target, without the
/// widgets Goldberry composites over it (ADR 0038). For checking what the board looks like, and the
/// seed of the golden pictures of M3.
///
/// A readback can only be awaited once its frame is submitted, which the toolkit does after
/// [BoardRenderer#render] returns, so the pixels are collected at the start of the next frame.
public final class FrameCapture {

    private final long frame;
    private final Consumer<Picture> sink;
    private Readback pending;
    private boolean done;

    /// @param frame the renderer's frame number to read, from 1
    /// @param sink  handed the picture on the UI thread, once
    public FrameCapture(long frame, Consumer<Picture> sink) {
        if (frame < 1) {
            throw new IllegalArgumentException("frames count from 1: " + frame);
        }
        this.frame = frame;
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /// Whether the picture has been handed over.
    public boolean isDone() {
        return done;
    }

    /// Hands over the picture recorded in an earlier, submitted frame, if there is one.
    void collect() {
        var readback = pending;
        if (readback == null) {
            return;
        }
        pending = null;
        try (readback) {
            var pixels = readback.await();
            done = true;
            sink.accept(new Picture(readback.width(), readback.height(), pixels));
        }
    }

    /// Records the read of `colour` when `number` is the frame asked for.
    void recorded(long number, GpuFrame gpuFrame, GpuTexture colour) {
        if (!done && pending == null && number >= frame) {
            pending = gpuFrame.readback(colour);
        }
    }

    /// Gives back a read that will not be collected.
    void close() {
        if (pending != null) {
            pending.close();
            pending = null;
        }
    }

    /// Premultiplied BGRA, top row first, tightly packed, as the canvas's target holds it.
    public record Picture(int width, int height, ByteBuffer bgra) {

        public Picture {
            Objects.requireNonNull(bgra, "bgra");
            if ((long) width * height * 4 != bgra.remaining()) {
                throw new IllegalArgumentException(
                        "%dx%d BGRA is %d bytes, not %d".formatted(width, height, width * height * 4, bgra.remaining()));
            }
        }

        /// The pixel at `(x, y)` as 0xAARRGGBB.
        public int argb(int x, int y) {
            var at = bgra.position() + (y * width + x) * 4;
            return (bgra.get(at + 3) & 0xFF) << 24 | (bgra.get(at + 2) & 0xFF) << 16
                    | (bgra.get(at + 1) & 0xFF) << 8 | bgra.get(at) & 0xFF;
        }
    }
}
