package io.github.digitalsmile.tavern.tools.premium.align;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/// A grey picture as floats, row by row, and its gradient magnitude: what the aligner compares.
/// Gradients rather than brightness, because the premium videos are graded differently from the
/// static art and move, while edges stay where they are.
///
/// @param width  pixels per row
/// @param height rows
/// @param pixels `width × height` values
public record LumaImage(int width, int height, float[] pixels) {

    public LumaImage {
        if (width < 1 || height < 1 || pixels.length != width * height) {
            throw new IllegalArgumentException("a " + width + "×" + height + " image needs " + width * height
                    + " pixels, got " + pixels.length);
        }
    }

    /// `image` scaled to `width × height` (bilinear) as Rec. 601 luma.
    public static LumaImage of(BufferedImage image, int width, int height) {
        var scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = scaled.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(image, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        int[] rgb = scaled.getRGB(0, 0, width, height, null, 0, width);
        var luma = new float[rgb.length];
        for (int i = 0; i < rgb.length; i++) {
            int p = rgb[i];
            luma[i] = 0.299f * ((p >> 16) & 0xff) + 0.587f * ((p >> 8) & 0xff) + 0.114f * (p & 0xff);
        }
        return new LumaImage(width, height, luma);
    }

    public float at(int x, int y) {
        return pixels[y * width + x];
    }

    /// Central-difference gradient magnitude; the one-pixel border is 0.
    public LumaImage gradient() {
        var out = new float[pixels.length];
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                float gx = at(x + 1, y) - at(x - 1, y);
                float gy = at(x, y + 1) - at(x, y - 1);
                out[y * width + x] = (float) Math.sqrt(gx * gx + gy * gy);
            }
        }
        return new LumaImage(width, height, out);
    }
}
