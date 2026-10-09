package io.github.digitalsmile.gwent.tools.menu;

import java.util.Objects;

/// What moves in a painted backdrop (ADR 0129), found from its colours: the mask the menu's shader
/// animates it by.
///
/// - **Red, the flames.** A pixel is flame as far as it is both bright and warm: red near its top,
///   green well up (yellow-white cores and orange tongues, not a red sky), and red well above blue
///   (not moonlight, not a pale sky). Blurred a little, so a flame's edge sways softly.
/// - **Green, the firelight.** The flames blurred wide and scaled so the brightest is 1: how much of
///   a pixel's light comes from a fire. It flickers there, and embers rise where it is strong.
/// - Blue 0 and alpha opaque: unused.
///
/// Works on `0xAARRGGBB` pixels of the picture already scaled to the mask's size.
public final class BackdropMask {

    /// Where flame begins and is full, per test: red, green, and red over blue.
    static final double RED_FROM = 215;
    static final double RED_FULL = 245;
    static final double GREEN_FROM = 120;
    static final double GREEN_FULL = 180;
    static final double WARM_FROM = 50;
    static final double WARM_FULL = 110;
    /// The blurs' standard deviations, as a share of the mask's width.
    static final double FLAME_BLUR = 0.0018;
    static final double LIGHT_BLUR = 0.04;

    private BackdropMask() {
    }

    /// The mask of `argb`, a `width` × `height` picture, as `0xAARRGGBB` pixels of the same size.
    public static int[] of(int[] argb, int width, int height) {
        Objects.requireNonNull(argb, "argb");
        if (argb.length != width * height) {
            throw new IllegalArgumentException(width + " × " + height + " needs " + width * height + " pixels");
        }
        var flame = new double[argb.length];
        for (int i = 0; i < argb.length; i++) {
            flame[i] = flame(argb[i]);
        }
        var cores = blur(flame, width, height, Math.max(0.6, FLAME_BLUR * width));
        var light = blur(flame, width, height, LIGHT_BLUR * width);
        double brightest = 0;
        for (double value : light) {
            brightest = Math.max(brightest, value);
        }
        var mask = new int[argb.length];
        for (int i = 0; i < mask.length; i++) {
            int red = byteOf(Math.min(1, cores[i] * 1.6));
            int green = brightest > 0 ? byteOf(light[i] / brightest) : 0;
            mask[i] = 0xFF000000 | red << 16 | green << 8;
        }
        return mask;
    }

    /// How much of the pixel `argb` is flame, 0 to 1.
    static double flame(int argb) {
        int red = argb >>> 16 & 0xFF;
        int green = argb >>> 8 & 0xFF;
        int blue = argb & 0xFF;
        return ramp(red, RED_FROM, RED_FULL) * ramp(green, GREEN_FROM, GREEN_FULL)
                * ramp(red - blue, WARM_FROM, WARM_FULL);
    }

    private static double ramp(double value, double from, double full) {
        return Math.clamp((value - from) / (full - from), 0, 1);
    }

    private static int byteOf(double value) {
        return (int) Math.round(Math.clamp(value, 0, 1) * 255);
    }

    /// `values` blurred by a Gaussian of `sigma` pixels: across, then down; edges held.
    static double[] blur(double[] values, int width, int height, double sigma) {
        int radius = (int) Math.ceil(sigma * 3);
        var kernel = new double[radius * 2 + 1];
        double sum = 0;
        for (int i = -radius; i <= radius; i++) {
            kernel[i + radius] = Math.exp(-i * i / (2 * sigma * sigma));
            sum += kernel[i + radius];
        }
        for (int i = 0; i < kernel.length; i++) {
            kernel[i] /= sum;
        }
        var across = new double[values.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double total = 0;
                for (int k = -radius; k <= radius; k++) {
                    total += values[y * width + Math.clamp(x + k, 0, width - 1)] * kernel[k + radius];
                }
                across[y * width + x] = total;
            }
        }
        var down = new double[values.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double total = 0;
                for (int k = -radius; k <= radius; k++) {
                    total += across[Math.clamp(y + k, 0, height - 1) * width + x] * kernel[k + radius];
                }
                down[y * width + x] = total;
            }
        }
        return down;
    }
}
