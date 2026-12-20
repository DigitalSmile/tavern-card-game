package io.github.digitalsmile.tavern.tools.atlas.preview;

import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.AtlasManifest;
import io.github.digitalsmile.tavern.faces.atlas.BakedSprite;
import io.github.digitalsmile.tavern.faces.layout.FaceSample;
import io.github.digitalsmile.tavern.faces.layout.FrameKeys;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

/// Draws card faces from a baked frame set alone: every piece of a sprite is cut from its page and
/// stretched over its card-space rectangle, layer by layer. The check that the manifest is enough to compose
/// a face, done the way the game's face composer does (design system, card face layers).
public final class FacePreview {

    private final AtlasManifest manifest;
    private final BiFunction<AtlasKind, Integer, BufferedImage> page;

    /// @param page the image of an atlas page, by atlas and page index
    public FacePreview(AtlasManifest manifest, BiFunction<AtlasKind, Integer, BufferedImage> page) {
        this.manifest = manifest;
        this.page = page;
    }

    /// A drawn face and the keys it wanted that the frame set lacks.
    public record Face(BufferedImage image, List<String> missing) {
    }

    /// The face at `scale` of card space, over `art` (or a dark gradient without one).
    public Face draw(FaceSample sample, Optional<BufferedImage> art, double scale) {
        int w = (int) Math.round(FrameKeys.CARD_WIDTH * scale);
        int h = (int) Math.round(FrameKeys.CARD_HEIGHT * scale);
        var face = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        var g = face.createGraphics();
        var missing = new ArrayList<String>();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            if (art.isPresent()) {
                g.drawImage(art.get(), 0, 0, w, h, null);
            } else {
                g.setPaint(new GradientPaint(0, 0, new Color(0x4a4038), 0, h, new Color(0x15110e)));
                g.fillRect(0, 0, w, h);
            }
            for (var key : sample.sprites()) {
                var sprite = manifest.sprite(key);
                if (sprite.isEmpty() || sprite.get().pieces().getFirst().card().isEmpty()) {
                    missing.add(key);
                    continue;
                }
                draw(g, sprite.get(), scale);
            }
        } finally {
            g.dispose();
        }
        return new Face(face, List.copyOf(missing));
    }

    private void draw(Graphics2D g, BakedSprite sprite, double scale) {
        for (var piece : sprite.pieces()) {
            var card = piece.card().orElseThrow();
            var src = piece.rect();
            var image = page.apply(sprite.atlas(), piece.page());
            int dx1 = (int) Math.round(card.x() * scale);
            int dy1 = (int) Math.round(card.y() * scale);
            int dx2 = (int) Math.round(card.right() * scale);
            int dy2 = (int) Math.round(card.bottom() * scale);
            g.drawImage(image, dx1, dy1, dx2, dy2, src.x(), src.y(), src.right(), src.bottom(), null);
        }
    }
}
