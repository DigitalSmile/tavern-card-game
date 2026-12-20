package io.github.digitalsmile.tavern.tools.common;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/// A card face as the card database draws one: the art (static picture or a premium video frame)
/// stretched to the border's size, the border on top. Both art and border have the art's aspect
/// (992:1424 and 497:713), so nothing is cropped. For checking the baked streams by eye; the game
/// composes faces on the GPU (design system, card face layers).
public final class CardFace {

    private CardFace() {
    }

    /// `art` under `border`, at the border's size.
    public static BufferedImage compose(BufferedImage art, BufferedImage border) {
        var face = new BufferedImage(border.getWidth(), border.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var graphics = face.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(art, 0, 0, border.getWidth(), border.getHeight(), null);
            graphics.drawImage(border, 0, 0, null);
        } finally {
            graphics.dispose();
        }
        return face;
    }

    /// The faces left to right, `gap` pixels apart, on a dark background, all at the first face's height.
    public static BufferedImage sideBySide(int gap, BufferedImage... faces) {
        if (faces.length == 0) {
            throw new IllegalArgumentException("no faces");
        }
        int height = faces[0].getHeight();
        int width = gap * (faces.length + 1);
        for (var face : faces) {
            width += scaledWidth(face, height);
        }
        var sheet = new BufferedImage(width, height + 2 * gap, BufferedImage.TYPE_INT_RGB);
        var graphics = sheet.createGraphics();
        try {
            graphics.setColor(new Color(0x1b1b1b));
            graphics.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            int x = gap;
            for (var face : faces) {
                int w = scaledWidth(face, height);
                graphics.drawImage(face, x, gap, w, height, null);
                x += w + gap;
            }
        } finally {
            graphics.dispose();
        }
        return sheet;
    }

    private static int scaledWidth(BufferedImage face, int height) {
        return (int) Math.round(face.getWidth() * height / (double) face.getHeight());
    }
}
