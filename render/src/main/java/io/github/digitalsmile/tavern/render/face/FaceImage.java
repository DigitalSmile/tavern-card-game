package io.github.digitalsmile.tavern.render.face;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// A composed card face ready for the face texture array (ADR 0049): premultiplied BGRA, tightly
/// packed, at [#WIDTH] × [#HEIGHT], with every mip level down to one texel. The levels are made on
/// the CPU, by a 2 × 2 box filter of premultiplied texels, so an upload needs no GPU blit and the
/// array needs no colour-target usage.
///
/// @param levels level 0 first; level `n` is `max(1, WIDTH >> n)` × `max(1, HEIGHT >> n)`
public record FaceImage(List<ByteBuffer> levels) {

    /// A face's size in the array: the card's aspect (0.697) at a width the hand shows sharply.
    public static final int WIDTH = 256;
    public static final int HEIGHT = 368;
    /// Levels of the full chain for [#WIDTH] × [#HEIGHT].
    public static final int LEVELS = 32 - Integer.numberOfLeadingZeros(Math.max(WIDTH, HEIGHT));

    public FaceImage {
        levels = List.copyOf(levels);
        if (levels.size() != LEVELS) {
            throw new IllegalArgumentException("a face has " + LEVELS + " levels, not " + levels.size());
        }
        for (int level = 0; level < LEVELS; level++) {
            var expected = (long) width(level) * height(level) * 4;
            if (levels.get(level).remaining() != expected) {
                throw new IllegalArgumentException("level " + level + " holds " + levels.get(level).remaining()
                        + " bytes, not " + expected);
            }
        }
    }

    /// The face whose level 0 is `pixels` (premultiplied BGRA, [#WIDTH] × [#HEIGHT], tightly packed,
    /// read from its position), with the levels below made from it.
    public static FaceImage of(ByteBuffer pixels) {
        Objects.requireNonNull(pixels, "pixels");
        var levels = new ArrayList<ByteBuffer>(LEVELS);
        var base = ByteBuffer.allocate(WIDTH * HEIGHT * 4).order(ByteOrder.nativeOrder());
        base.put(pixels.duplicate().limit(pixels.position() + WIDTH * HEIGHT * 4)).flip();
        levels.add(base);
        for (int level = 1; level < LEVELS; level++) {
            levels.add(halve(levels.get(level - 1), width(level - 1), height(level - 1)));
        }
        return new FaceImage(levels);
    }

    /// A face of one premultiplied BGRA colour: tests, and a stand-in.
    public static FaceImage filled(int bgra) {
        var pixels = ByteBuffer.allocate(WIDTH * HEIGHT * 4).order(ByteOrder.LITTLE_ENDIAN);
        while (pixels.hasRemaining()) {
            pixels.putInt(bgra);
        }
        return of(pixels.flip());
    }

    public static int width(int level) {
        return Math.max(1, WIDTH >> level);
    }

    public static int height(int level) {
        return Math.max(1, HEIGHT >> level);
    }

    /// The level below `source` (`width` × `height`): each texel the mean of the 2 × 2 block above
    /// it, the last row or column repeated where the size is odd.
    static ByteBuffer halve(ByteBuffer source, int width, int height) {
        int w = Math.max(1, width >> 1);
        int h = Math.max(1, height >> 1);
        var out = ByteBuffer.allocate(w * h * 4).order(ByteOrder.nativeOrder());
        for (int y = 0; y < h; y++) {
            int y0 = Math.min(2 * y, height - 1);
            int y1 = Math.min(2 * y + 1, height - 1);
            for (int x = 0; x < w; x++) {
                int x0 = Math.min(2 * x, width - 1);
                int x1 = Math.min(2 * x + 1, width - 1);
                for (int channel = 0; channel < 4; channel++) {
                    int sum = (source.get((y0 * width + x0) * 4 + channel) & 0xFF)
                            + (source.get((y0 * width + x1) * 4 + channel) & 0xFF)
                            + (source.get((y1 * width + x0) * 4 + channel) & 0xFF)
                            + (source.get((y1 * width + x1) * 4 + channel) & 0xFF);
                    out.put((byte) ((sum + 2) >> 2));
                }
            }
        }
        return out.flip();
    }
}
