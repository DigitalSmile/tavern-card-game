package io.github.digitalsmile.tavern.tools.premium.align;

/// Where a premium video's picture lies on its card's static art, in art pixels: the video's
/// whole frame maps onto the rectangle `x, y, width, height` (which may reach past the art's
/// edges when the video shows more than the art).
///
/// @param score normalised cross-correlation of the gradients at the best match, -1 to 1
public record Alignment(int x, int y, int width, int height, double score) {

    /// Below this score the rectangle is most likely wrong. Above it, it is often right but not
    /// reliably: many premium loops are re-staged scenes (figures moved, re-posed, re-lit) that no
    /// rectangle maps onto the art, and in the full bake such loops scored up to about 0.36 while
    /// some real matches scored 0.13 (ADR 0025). So the renderer never relies on it for a
    /// seamless swap; it is a hint for framing.
    public static final double TRUSTED_SCORE = 0.25;

    public boolean trusted() {
        return score >= TRUSTED_SCORE;
    }

    /// Share of the art's width the video covers, e.g. 0.86 for a video zoomed in on the art.
    public double coverage(int artWidth) {
        return width / (double) artWidth;
    }
}
