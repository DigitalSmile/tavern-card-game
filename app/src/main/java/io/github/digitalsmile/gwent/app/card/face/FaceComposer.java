package io.github.digitalsmile.gwent.app.card.face;

import dev.goldberry.assets.BundledFont;
import dev.goldberry.image.Image;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.render.PixelBuffer;
import dev.goldberry.render.model.DisplayScale;
import dev.goldberry.render.model.PhysicalRect;
import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.model.PixelFormat;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.gwent.faces.atlas.BakedSprite;
import io.github.digitalsmile.gwent.faces.layout.FaceSample;
import io.github.digitalsmile.gwent.faces.layout.FrameKeys;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// Draws card faces into pixel buffers with Goldberry's painter (ADR 0049), the way gwent.one stacks
/// a card (ADR 0040: the art, then the frame layers by the manifest's card-space rectangles), plus the
/// card's name:
///
/// - [CardStyle#ARTWORK] front: the art, the frame sprites (border, banner, provision, trinket,
///   rarity; not the power and armor numbers, which change and are painted over the scene), and the
///   name on a dark ribbon above the bottom border;
/// - [CardStyle#SIMPLE] front: transparent but for the name, which lands on the procedural face's
///   banner;
/// - [CardStyle#ARTWORK] back: the faction's card back; a simple back is the procedural one.
///
/// Without the dump's art a front shows a dark gradient; without the baked frame set, no frame. The
/// buffers are premultiplied BGRA. One thread at a time.
public final class FaceComposer {

    /// The name ribbon of an artwork face, in fractions of the face: left, top, right (without and with
    /// a provision badge to its right), bottom.
    static final double RIBBON_LEFT = 0.075;
    static final double RIBBON_TOP = 0.795;
    static final double RIBBON_RIGHT = 0.925;
    static final double RIBBON_RIGHT_BEFORE_PROVISION = 0.745;
    static final double RIBBON_BOTTOM = 0.915;
    /// The procedural face's banner (the card shader darkens `v > 0.80`), inside its frame.
    static final double BANNER_LEFT = 0.07;
    static final double BANNER_TOP = 0.805;
    static final double BANNER_RIGHT = 0.93;
    static final double BANNER_BOTTOM = 0.96;

    static final int RIBBON = 0xD8130E0A;
    static final int RIBBON_EDGE = 0xFFB8954A;
    static final int NAME_ON_ART = 0xFFF4E2B0;
    static final int NAME_ON_BANNER = 0xFFEDE3CF;
    static final int NO_ART_TOP = 0xFF4A4038;

    private final Optional<FaceAssets> assets;
    private final Optional<FrameAtlas> atlas;
    private final Map<Long, Font> fonts = new HashMap<>();

    /// A composer over `assets`, or a simple one when there are none.
    public FaceComposer(Optional<FaceAssets> assets) {
        this.assets = Objects.requireNonNull(assets, "assets");
        this.atlas = assets.flatMap(FaceAssets::frameAtlas);
    }

    /// Whether the art and the frame set are there, so [CardStyle#ARTWORK] shows more than names.
    public boolean hasArtwork() {
        return assets.isPresent() && atlas.isPresent();
    }

    /// The face `request` asks for, `width` × `height` pixels, premultiplied BGRA, tightly packed.
    public synchronized PixelBuffer compose(FaceRequest request, int width, int height) {
        var buffer = PixelBuffer.allocate(new PhysicalSize(width, height), PixelFormat.BGRA32_PREMULTIPLIED);
        var frame = Frame.over(buffer, DisplayScale.ONE, 0);
        try {
            frame.fill(0);
            switch (request) {
                case FaceRequest.Front front when front.style() == CardStyle.ARTWORK -> artwork(frame, front, width, height);
                case FaceRequest.Front front -> name(frame, front.name(), width, height, BANNER_LEFT, BANNER_TOP,
                        BANNER_RIGHT, BANNER_BOTTOM, NAME_ON_BANNER);
                case FaceRequest.Back back when back.style() == CardStyle.ARTWORK ->
                        sprite(frame, "back." + FrameKeys.key(back.faction()), width, height);
                case FaceRequest.Back _ -> {
                }
            }
        } finally {
            frame.end();
        }
        return buffer;
    }

    private void artwork(Frame frame, FaceRequest.Front front, int width, int height) {
        var def = front.def();
        var art = assets.flatMap(found -> found.art(def.artId()));
        if (art.isPresent()) {
            frame.drawImage(Image.decode(art.get()).scaled(width, height), 0, 0);
        } else {
            frame.fillRect(0, 0, width, height, NO_ART_TOP);
        }
        for (var key : sprites(def)) {
            sprite(frame, key, width, height);
        }
        boolean provision = def.type() != CardType.LEADER_ABILITY && def.provision() > 0;
        double right = provision ? RIBBON_RIGHT_BEFORE_PROVISION : RIBBON_RIGHT;
        double x = RIBBON_LEFT * width;
        double y = RIBBON_TOP * height;
        double w = (right - RIBBON_LEFT) * width;
        double h = (RIBBON_BOTTOM - RIBBON_TOP) * height;
        var ribbon = Path.roundRect(x, y, w, h, h * 0.18);
        frame.fillPath(ribbon, RIBBON);
        frame.fillRect((float) x, (float) (y + h - Math.max(1, height / 300.0)), (float) w,
                (float) Math.max(1, height / 300.0), RIBBON_EDGE);
        name(frame, front.name(), width, height, RIBBON_LEFT + 0.02, RIBBON_TOP, right - 0.02, RIBBON_BOTTOM, NAME_ON_ART);
    }

    /// The frame sprites of `def`'s face, bottom to top, without the numbers that change in play.
    List<String> sprites(CardDef def) {
        var leader = def.type() == CardType.LEADER_ABILITY;
        var icon = leader && atlas.flatMap(found -> found.sprite("ability_icon." + def.id())).isPresent()
                ? Optional.of(Integer.toString(def.id())) : Optional.<String>empty();
        var sample = new FaceSample(def.faction(), def.type(), def.color(), def.rarity(), def.power(), 0,
                def.provision(), icon);
        var keys = new ArrayList<String>();
        for (var key : sample.sprites()) {
            if (!key.startsWith("power.")) {
                keys.add(key);
            }
        }
        return keys;
    }

    /// Draws the sprite `key` over the card, if the frame set has it.
    private void sprite(Frame frame, String key, int width, int height) {
        atlas.ifPresent(found -> found.sprite(key).ifPresent(sprite -> draw(frame, found, sprite, width, height)));
    }

    private static void draw(Frame frame, FrameAtlas atlas, BakedSprite sprite, int width, int height) {
        double sx = width / (double) FrameKeys.CARD_WIDTH;
        double sy = height / (double) FrameKeys.CARD_HEIGHT;
        for (var piece : sprite.pieces()) {
            var card = piece.card();
            if (card.isEmpty()) {
                continue;
            }
            var page = atlas.page(sprite.atlas(), piece.page(), sx, sy);
            var rect = piece.rect();
            // The page is scaled by sx × sy; the piece's pixels there, rounded outwards inside the page.
            int x0 = Math.max(0, (int) Math.floor(rect.x() * sx));
            int y0 = Math.max(0, (int) Math.floor(rect.y() * sy));
            int x1 = Math.min(page.width(), (int) Math.ceil(rect.right() * sx));
            int y1 = Math.min(page.height(), (int) Math.ceil(rect.bottom() * sy));
            if (x1 <= x0 || y1 <= y0) {
                continue;
            }
            var to = card.get();
            frame.drawImage(page, new PhysicalRect(x0, y0, x1 - x0, y1 - y0), to.x() * sx, to.y() * sy,
                    to.width() * sx, to.height() * sy, 1);
        }
    }

    /// `name` in the box of fractions `left, top, right, bottom`: one line if it fits, else two, the
    /// font shrinking to fit, the last line cut with an ellipsis if it must.
    private void name(Frame frame, String name, int width, int height, double left, double top, double right,
                      double bottom, int ink) {
        if (name.isBlank()) {
            return;
        }
        double boxWidth = (right - left) * width;
        double boxHeight = (bottom - top) * height;
        var fit = NameLayout.fit(name, boxWidth, boxHeight, width / 13.5, width / 22.0,
                (size, text) -> font(size).widthOf(text));
        var font = font(fit.size());
        double lineHeight = fit.size() * NameLayout.LINE_SPACING;
        double first = top * height + (boxHeight - lineHeight * fit.lines().size()) / 2;
        for (int i = 0; i < fit.lines().size(); i++) {
            var line = fit.lines().get(i);
            double x = left * width + (boxWidth - font.widthOf(line)) / 2;
            double baseline = first + lineHeight * i + (lineHeight + font.ascent() - font.descent()) / 2;
            font.draw(frame, x, baseline, line, ink);
        }
    }

    /// The name font at `size` pixels, kept for the composer's life.
    private Font font(double size) {
        long key = Math.round(size * 4);
        return fonts.computeIfAbsent(key, _ -> Font.bundled(BundledFont.UI_STRONG, key / 4.0));
    }
}
