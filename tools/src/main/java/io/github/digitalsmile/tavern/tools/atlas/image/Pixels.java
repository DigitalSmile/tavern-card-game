package io.github.digitalsmile.tavern.tools.atlas.image;

import io.github.digitalsmile.tavern.faces.geom.Rect;

import java.awt.image.BufferedImage;
import java.util.Optional;

/// A picture as non-premultiplied ARGB words, row by row. Every atlas step works on these, so a
/// paletted, grey or RGB source behaves like any other once read.
public record Pixels(int width, int height, int[] argb) {

    public Pixels {
        if (argb.length != width * height) {
            throw new IllegalArgumentException(argb.length + " pixels for " + width + "×" + height);
        }
    }

    /// A transparent picture.
    public static Pixels blank(int width, int height) {
        return new Pixels(width, height, new int[width * height]);
    }

    public static Pixels of(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        return new Pixels(w, h, image.getRGB(0, 0, w, h, null, 0, w));
    }

    public BufferedImage toImage() {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, width, height, argb, 0, width);
        return image;
    }

    public int get(int x, int y) {
        return argb[y * width + x];
    }

    public void set(int x, int y, int value) {
        argb[y * width + x] = value;
    }

    public static int alpha(int argb) {
        return argb >>> 24;
    }

    /// The smallest rectangle holding every pixel with alpha above zero; empty for a fully
    /// transparent picture.
    public Optional<Rect> alphaBounds() {
        int minX = width;
        int minY = height;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < height; y++) {
            int row = y * width;
            for (int x = 0; x < width; x++) {
                if (alpha(argb[row + x]) != 0) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = y;
                }
            }
        }
        return maxX < 0 ? Optional.empty() : Optional.of(new Rect(minX, minY, maxX - minX + 1, maxY - minY + 1));
    }

    /// The largest rectangle of fully transparent pixels (the first found, row by row, on equal
    /// areas); empty when no pixel is transparent. Row by row, each column's run of transparent
    /// pixels ending in the row forms a histogram whose largest rectangle a stack finds in one pass.
    public Optional<Rect> largestTransparentRect() {
        var heights = new int[width];
        var stack = new int[width + 1];
        long bestArea = 0;
        Rect best = null;
        for (int y = 0; y < height; y++) {
            int row = y * width;
            for (int x = 0; x < width; x++) {
                heights[x] = alpha(argb[row + x]) == 0 ? heights[x] + 1 : 0;
            }
            int top = 0;
            for (int x = 0; x <= width; x++) {
                int h = x == width ? 0 : heights[x];
                while (top > 0 && heights[stack[top - 1]] >= h) {
                    int tall = heights[stack[--top]];
                    int left = top == 0 ? 0 : stack[top - 1] + 1;
                    long area = (long) tall * (x - left);
                    if (area > bestArea) {
                        bestArea = area;
                        best = new Rect(left, y - tall + 1, x - left, tall);
                    }
                }
                stack[top++] = x;
            }
        }
        return Optional.ofNullable(best);
    }

    /// A copy of the part inside `rect`.
    public Pixels crop(Rect rect) {
        if (rect.x() < 0 || rect.y() < 0 || rect.right() > width || rect.bottom() > height) {
            throw new IllegalArgumentException(rect + " is outside " + width + "×" + height);
        }
        var out = new int[rect.width() * rect.height()];
        for (int y = 0; y < rect.height(); y++) {
            System.arraycopy(argb, (rect.y() + y) * width + rect.x(), out, y * rect.width(), rect.width());
        }
        return new Pixels(rect.width(), rect.height(), out);
    }

    /// Copies `sprite` with its top-left corner at (`x`, `y`) and repeats its outermost rows and
    /// columns `gutter` pixels outwards, corners included. A sampler that reads half a texel past
    /// the sprite's edge then sees the edge again, not the neighbour.
    public void blit(Pixels sprite, int x, int y, int gutter) {
        for (int sy = -gutter; sy < sprite.height + gutter; sy++) {
            int from = Math.clamp(sy, 0, sprite.height - 1);
            for (int sx = -gutter; sx < sprite.width + gutter; sx++) {
                set(x + sx, y + sy, sprite.get(Math.clamp(sx, 0, sprite.width - 1), from));
            }
        }
    }
}
