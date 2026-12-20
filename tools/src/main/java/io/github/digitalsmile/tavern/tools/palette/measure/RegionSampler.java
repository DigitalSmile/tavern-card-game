package io.github.digitalsmile.tavern.tools.palette.measure;

import io.github.digitalsmile.tavern.faces.geom.Rect;

import java.awt.image.BufferedImage;
import java.util.List;

/// Reads the pixels of regions of a picture.
public final class RegionSampler {

    private RegionSampler() {
    }

    /// The `0xRRGGBB` values of every pixel in `regions` of `image`, region by region.
    ///
    /// @throws IllegalArgumentException for a region outside the picture
    public static int[] pixels(BufferedImage image, List<Rect> regions) {
        var bounds = new Rect(0, 0, image.getWidth(), image.getHeight());
        int total = 0;
        for (var region : regions) {
            if (region.isEmpty() || !bounds.contains(region)) {
                throw new IllegalArgumentException("region " + region + " is empty or outside the "
                        + image.getWidth() + "×" + image.getHeight() + " picture");
            }
            total += region.width() * region.height();
        }
        var out = new int[total];
        int at = 0;
        for (var region : regions) {
            image.getRGB(region.x(), region.y(), region.width(), region.height(), out, at, region.width());
            at += region.width() * region.height();
        }
        for (int i = 0; i < out.length; i++) {
            out[i] &= 0xFFFFFF;
        }
        return out;
    }
}
