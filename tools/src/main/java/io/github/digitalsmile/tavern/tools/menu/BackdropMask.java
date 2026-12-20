package io.github.digitalsmile.tavern.tools.menu;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// What moves in a painted backdrop (ADR 0129), found from its colours: the mask the menu's shader
/// animates it by.
///
/// - **Red, the flames.** A pixel is flame as far as it is both bright and warm: red near its top,
///   green well up (yellow-white cores and orange tongues, not a red sky), and red well above blue
///   (not moonlight, not a pale sky). Blurred a little, so a flame's edge sways softly.
/// - **Green, the firelight.** The flames blurred wide and scaled so the brightest is 1: how much of
///   a pixel's light comes from a fire. It flickers there, and embers rise where it is strong.
/// - **Blue, the hearth's share** (ADR 0131). How much of a pixel's firelight comes from a big fire
///   (a hearth, a campfire, a brazier) rather than from candles and lanterns: the flames that make
///   one patch of at least [#BIG_FIRE] of the picture, their light blurred as the green is, over all
///   the light. A hearth's light breathes slower and deeper than a candle's.
/// - Alpha opaque: unused (the decoder premultiplies, so an alpha channel would darken the others).
///
/// A picture's [StillAreas] are no flame, whatever their colours.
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
    /// How much of a pixel must be flame to join a fire's patch, and the share of the picture a patch
    /// must cover to be a big fire: a candle flame of the quarter-size pictures covers up to 0.0008 of it, the
    /// smallest brazier 0.0012.
    static final double PATCH = 0.25;
    static final double BIG_FIRE = 0.001;
    /// Below this much firelight a pixel's share is not told: 0.
    static final double DARK = 1e-4;

    private BackdropMask() {
    }

    /// The mask of `argb`, a `width` × `height` picture, as `0xAARRGGBB` pixels of the same size.
    public static int[] of(int[] argb, int width, int height) {
        return of(argb, width, height, List.of());
    }

    /// The mask of `argb` with nothing moving in the areas `still`.
    public static int[] of(int[] argb, int width, int height, List<StillAreas.Area> still) {
        Objects.requireNonNull(argb, "argb");
        Objects.requireNonNull(still, "still");
        if (argb.length != width * height) {
            throw new IllegalArgumentException(width + " × " + height + " needs " + width * height + " pixels");
        }
        var flame = new double[argb.length];
        for (int i = 0; i < argb.length; i++) {
            double u = (i % width + 0.5) / width;
            double v = (i / width + 0.5) / height;
            flame[i] = still.stream().anyMatch(area -> area.contains(u, v)) ? 0 : flame(argb[i]);
        }
        var cores = blur(flame, width, height, Math.max(0.6, FLAME_BLUR * width));
        var light = blur(flame, width, height, LIGHT_BLUR * width);
        var hearth = blur(bigFires(flame, width, height), width, height, LIGHT_BLUR * width);
        double brightest = 0;
        for (double value : light) {
            brightest = Math.max(brightest, value);
        }
        var mask = new int[argb.length];
        for (int i = 0; i < mask.length; i++) {
            int red = byteOf(Math.min(1, cores[i] * 1.6));
            int green = brightest > 0 ? byteOf(light[i] / brightest) : 0;
            int blue = light[i] > DARK ? byteOf(hearth[i] / light[i]) : 0;
            mask[i] = 0xFF000000 | red << 16 | green << 8 | blue;
        }
        return mask;
    }

    /// `flame` kept only where it belongs to a big fire: a patch of pixels at least [#PATCH] flame,
    /// touching side by side, that covers at least [#BIG_FIRE] of the picture.
    static double[] bigFires(double[] flame, int width, int height) {
        var big = new double[flame.length];
        var seen = new boolean[flame.length];
        int least = (int) Math.ceil(BIG_FIRE * flame.length);
        var patch = new ArrayList<Integer>();
        var queue = new ArrayDeque<Integer>();
        for (int start = 0; start < flame.length; start++) {
            if (seen[start] || flame[start] < PATCH) {
                continue;
            }
            patch.clear();
            seen[start] = true;
            queue.add(start);
            while (!queue.isEmpty()) {
                int at = queue.poll();
                patch.add(at);
                int x = at % width;
                int y = at / width;
                for (int next : new int[]{x > 0 ? at - 1 : -1, x < width - 1 ? at + 1 : -1,
                        y > 0 ? at - width : -1, y < height - 1 ? at + width : -1}) {
                    if (next >= 0 && !seen[next] && flame[next] >= PATCH) {
                        seen[next] = true;
                        queue.add(next);
                    }
                }
            }
            if (patch.size() >= least) {
                patch.forEach(at -> big[at] = flame[at]);
            }
        }
        return big;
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
