package io.github.digitalsmile.tavern.tools.premium.align;

import java.awt.image.BufferedImage;
import java.util.List;

/// Finds where video frames lie on the static art: the scale and offset at which a frame's
/// gradients correlate best with the art's (normalised cross-correlation), searched coarse to
/// fine. Several frames are tried and the best one counts, because a loop may start
/// mid-transition and only some of its frames resemble the still.
///
/// The video and the art keep their own aspect (no rotation, uniform scale). Measured on samples
/// of the 14.4.0 premium set, a video covers about 82–113% of its art's width at a per-card
/// offset, so the search spans 80–120%.
public final class ArtAligner {

    /// Art width of the coarse pass; the fine pass works at four times that.
    static final int COARSE_WIDTH = 62;
    static final int FINE_FACTOR = 4;
    static final double MIN_SCALE = 0.80;
    static final double MAX_SCALE = 1.20;
    static final double COARSE_STEP = 0.02;
    static final double FINE_STEP = 0.0025;
    /// Coarse search radius of the offset, in coarse pixels (about 16% of the art's width).
    static final int COARSE_RADIUS = 10;
    /// Fine search radius around the coarse result, in fine pixels.
    static final int FINE_RADIUS = 6;

    /// The best placement of any of `frames` on `art`.
    ///
    /// @throws IllegalArgumentException without frames
    public Alignment align(BufferedImage art, List<BufferedImage> frames) {
        if (frames.isEmpty()) {
            throw new IllegalArgumentException("no frames to align");
        }
        int coarseHeight = Math.round(art.getHeight() * COARSE_WIDTH / (float) art.getWidth());
        int fineWidth = COARSE_WIDTH * FINE_FACTOR;
        int fineHeight = Math.round(art.getHeight() * fineWidth / (float) art.getWidth());
        var coarseArt = LumaImage.of(art, COARSE_WIDTH, coarseHeight).gradient();
        var fineArt = LumaImage.of(art, fineWidth, fineHeight).gradient();
        Placement best = null;
        for (var frame : frames) {
            double aspect = frame.getHeight() / (double) frame.getWidth();
            var coarse = search(coarseArt, frame, aspect, MIN_SCALE, MAX_SCALE, COARSE_STEP, 0, 0, COARSE_RADIUS);
            var fine = search(fineArt, frame, aspect, coarse.scale - COARSE_STEP, coarse.scale + COARSE_STEP, FINE_STEP,
                    coarse.x * FINE_FACTOR, coarse.y * FINE_FACTOR, FINE_RADIUS);
            if (best == null || fine.score > best.score) {
                best = fine;
            }
        }
        double toArt = art.getWidth() / (double) fineWidth;
        int width = (int) Math.round(best.scale * art.getWidth());
        double aspect = frames.getFirst().getHeight() / (double) frames.getFirst().getWidth();
        return new Alignment((int) Math.round(best.x * toArt), (int) Math.round(best.y * toArt),
                width, (int) Math.round(width * aspect), best.score);
    }

    /// Video width as a share of the art's (`scale`), and the frame's top-left corner on the
    /// working-size art.
    private record Placement(double scale, int x, int y, double score) {
    }

    private static Placement search(LumaImage art, BufferedImage frame, double aspect, double fromScale,
                                    double toScale, double step, int centerX, int centerY, int radius) {
        Placement best = new Placement(fromScale, centerX, centerY, -2);
        int steps = (int) Math.round((toScale - fromScale) / step);
        for (int i = 0; i <= steps; i++) {
            double scale = fromScale + i * step;
            int width = (int) Math.round(scale * art.width());
            int height = (int) Math.round(scale * art.width() * aspect);
            if (width < 8 || height < 8) {
                continue;
            }
            var video = LumaImage.of(frame, width, height).gradient();
            for (int y = centerY - radius; y <= centerY + radius; y++) {
                for (int x = centerX - radius; x <= centerX + radius; x++) {
                    double score = correlation(art, video, x, y);
                    if (score > best.score) {
                        best = new Placement(scale, x, y, score);
                    }
                }
            }
        }
        return best;
    }

    /// Normalised cross-correlation of `video` placed at `(ox, oy)` on `art`, over the overlap
    /// (video border pixels excluded); -1 when less than half the video overlaps.
    static double correlation(LumaImage art, LumaImage video, int ox, int oy) {
        double sa = 0;
        double sv = 0;
        double saa = 0;
        double svv = 0;
        double sav = 0;
        int n = 0;
        int x0 = Math.max(2, -ox);
        int x1 = Math.min(video.width() - 2, art.width() - ox);
        int y0 = Math.max(2, -oy);
        int y1 = Math.min(video.height() - 2, art.height() - oy);
        for (int y = y0; y < y1; y++) {
            int artRow = (y + oy) * art.width() + ox;
            int videoRow = y * video.width();
            for (int x = x0; x < x1; x++) {
                double a = art.pixels()[artRow + x];
                double v = video.pixels()[videoRow + x];
                sa += a;
                sv += v;
                saa += a * a;
                svv += v * v;
                sav += a * v;
                n++;
            }
        }
        if (n < video.width() * video.height() / 2) {
            return -1;
        }
        double covariance = sav - sa * sv / n;
        double varianceArt = saa - sa * sa / n;
        double varianceVideo = svv - sv * sv / n;
        return covariance / Math.sqrt(varianceArt * varianceVideo + 1e-9);
    }
}
