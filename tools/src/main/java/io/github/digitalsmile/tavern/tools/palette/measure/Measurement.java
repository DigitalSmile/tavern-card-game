package io.github.digitalsmile.tavern.tools.palette.measure;

import io.github.digitalsmile.tavern.tools.palette.color.DeltaE;
import io.github.digitalsmile.tavern.tools.palette.color.Lab;

/// The colour of a set of pixels.
///
/// @param median per-channel median, `0xRRGGBB`: the value a token takes; robust against a few
///               stray pixels (an outline, a glint) in the region
/// @param mean   per-channel mean, `0xRRGGBB`
/// @param pixels how many pixels were sampled
/// @param spread mean CIEDE2000 distance of the pixels from the median: low for a flat region,
///               high for one that mixes colours (a gradient, a border, an icon)
public record Measurement(int median, int mean, int pixels, double spread) {

    /// Measures `rgb`, `0xRRGGBB` values (alpha ignored).
    ///
    /// @throws IllegalArgumentException without pixels
    public static Measurement of(int[] rgb) {
        if (rgb.length == 0) {
            throw new IllegalArgumentException("no pixels to measure");
        }
        var histograms = new int[3][256];
        long[] sums = new long[3];
        for (int c : rgb) {
            for (int channel = 0; channel < 3; channel++) {
                int value = (c >> (16 - 8 * channel)) & 0xFF;
                histograms[channel][value]++;
                sums[channel] += value;
            }
        }
        int median = 0;
        int mean = 0;
        for (int channel = 0; channel < 3; channel++) {
            median = median << 8 | median(histograms[channel], rgb.length);
            mean = mean << 8 | (int) Math.round(sums[channel] / (double) rgb.length);
        }
        var centre = Lab.of(median);
        double distance = 0;
        for (int c : rgb) {
            distance += DeltaE.ciede2000(centre, Lab.of(c & 0xFFFFFF));
        }
        return new Measurement(median, mean, rgb.length, distance / rgb.length);
    }

    /// The lower median of `count` values given as a histogram.
    private static int median(int[] histogram, int count) {
        int half = (count + 1) / 2;
        int seen = 0;
        for (int value = 0; value < histogram.length; value++) {
            seen += histogram[value];
            if (seen >= half) {
                return value;
            }
        }
        throw new IllegalStateException("empty histogram");
    }
}
