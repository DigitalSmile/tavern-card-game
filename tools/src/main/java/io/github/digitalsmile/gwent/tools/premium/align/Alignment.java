package io.github.digitalsmile.gwent.tools.premium.align;

/// Where a premium video's picture lies on its card's static art, in art pixels: the video's
/// whole frame maps onto the rectangle `x, y, width, height` (which may reach past the art's
/// edges when the video shows more than the art).
///
/// @param score normalised cross-correlation of the gradients at the best match, -1 to 1
public record Alignment(int x, int y, int width, int height, double score) {

    /// Below this score, check the match by eye (`--faces`). Measured on 12 cards: clear matches
    /// score 0.28–0.45; heavily animated loops that still match score 0.11–0.18; a placeholder
    /// card back instead of the art scored 0.09. So a low score flags a card, it doesn't reject it.
    public static final double TRUSTED_SCORE = 0.25;

    public boolean trusted() {
        return score >= TRUSTED_SCORE;
    }

    /// Share of the art's width the video covers, e.g. 0.86 for a video zoomed in on the art.
    public double coverage(int artWidth) {
        return width / (double) artWidth;
    }
}
