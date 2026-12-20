package io.github.digitalsmile.tavern.app.card.face;

import dev.goldberry.render.PixelBuffer;

/// Recolours drawn digits the way the card shader does (ADR 0053, ADR 0055): each pixel becomes the
/// tint scaled by the pixel's luminance, a little brighter, so a white digit with dark edges turns
/// into a green or red one with the same edges.
public final class DigitTint {

    /// How much brighter than its luminance a tinted pixel is (the shader's 1.15).
    static final double GAIN = 1.15;

    private DigitTint() {
    }

    /// Tints every pixel of `buffer`, premultiplied BGRA, with `argb`'s colour; alpha is kept.
    public static void apply(PixelBuffer buffer, int argb) {
        double red = (argb >>> 16 & 0xFF) / 255.0;
        double green = (argb >>> 8 & 0xFF) / 255.0;
        double blue = (argb & 0xFF) / 255.0;
        var pixels = buffer.pixels();
        int width = buffer.size().width();
        for (int y = 0; y < buffer.size().height(); y++) {
            int row = y * buffer.stride();
            for (int x = 0; x < width; x++) {
                int at = row + x * 4;
                int alpha = pixels.get(at + 3) & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                // Premultiplied channels give a premultiplied luminance: the result stays premultiplied.
                double light = (0.3 * (pixels.get(at + 2) & 0xFF) + 0.59 * (pixels.get(at + 1) & 0xFF)
                        + 0.11 * (pixels.get(at) & 0xFF)) * GAIN;
                pixels.put(at, channel(blue * light, alpha));
                pixels.put(at + 1, channel(green * light, alpha));
                pixels.put(at + 2, channel(red * light, alpha));
            }
        }
    }

    private static byte channel(double value, int alpha) {
        return (byte) Math.min(alpha, (int) Math.round(value));
    }
}
