package io.github.digitalsmile.tavern.render.board.art;

import dev.goldberry.image.Image;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

/// A decoded board picture ready to upload: BGRA, tightly packed, level 0 only; the GPU fills the
/// mips. The plates and materials are opaque, so premultiplied and straight colour are the same.
///
/// @param width  in texels
/// @param height in texels
/// @param texels `width * height * 4` bytes, read from their position
public record BoardPicture(int width, int height, ByteBuffer texels) {

    public BoardPicture {
        Objects.requireNonNull(texels, "texels");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("a picture of " + width + " × " + height);
        }
        if (texels.remaining() != (long) width * height * 4) {
            throw new IllegalArgumentException(width + " × " + height + " texels need " + (long) width * height * 4
                    + " bytes, not " + texels.remaining());
        }
    }

    /// The pixels of `image`, repacked when its rows have padding.
    public static BoardPicture of(Image image) {
        var pixels = image.pixels();
        int width = pixels.size().width();
        int height = pixels.size().height();
        int row = width * 4;
        var source = pixels.pixels().duplicate().order(ByteOrder.nativeOrder());
        if (pixels.stride() == row) {
            var copy = ByteBuffer.allocate(row * height).order(ByteOrder.nativeOrder());
            copy.put(source.position(0).limit(row * height)).flip();
            return new BoardPicture(width, height, copy);
        }
        var packed = ByteBuffer.allocate(row * height).order(ByteOrder.nativeOrder());
        for (int y = 0; y < height; y++) {
            packed.put(source.limit(y * pixels.stride() + row).position(y * pixels.stride()));
            source.limit(source.capacity());
        }
        return new BoardPicture(width, height, packed.flip());
    }

    /// A picture of one colour, `0xAARRGGBB`: tests, and a stand-in.
    public static BoardPicture filled(int width, int height, int argb) {
        var texels = ByteBuffer.allocate(width * height * 4).order(ByteOrder.nativeOrder());
        for (int i = 0; i < width * height; i++) {
            texels.put((byte) argb).put((byte) (argb >>> 8)).put((byte) (argb >>> 16)).put((byte) (argb >>> 24));
        }
        return new BoardPicture(width, height, texels.flip());
    }

    /// The texel at `(x, y)` as `0xAARRGGBB`.
    public int argb(int x, int y) {
        int at = texels.position() + (y * width + x) * 4;
        return (texels.get(at + 3) & 0xFF) << 24 | (texels.get(at + 2) & 0xFF) << 16 | (texels.get(at + 1) & 0xFF) << 8
                | texels.get(at) & 0xFF;
    }
}
