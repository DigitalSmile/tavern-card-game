package io.github.digitalsmile.tavern.app.card.face;

import dev.goldberry.assets.BundledFont;
import dev.goldberry.image.Image;
import dev.goldberry.paint.Frame;
import dev.goldberry.render.PixelBuffer;
import dev.goldberry.render.model.DisplayScale;
import dev.goldberry.render.model.PhysicalRect;
import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.model.PixelFormat;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.tavern.faces.atlas.BakedSprite;
import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.faces.layout.FaceSample;
import io.github.digitalsmile.tavern.faces.layout.FrameKeys;
import io.github.digitalsmile.tavern.render.face.DigitSheet;
import io.github.digitalsmile.tavern.render.face.FaceImage;
import io.github.digitalsmile.tavern.render.face.NumberSheet;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntFunction;

/// Draws card faces into pixel buffers with Goldberry's painter (ADR 0049), the way the card database stacks
/// a card (ADR 0040: the art, then the frame layers by the manifest's card-space rectangles):
///
/// - [CardStyle#ARTWORK] front: the art and the frame sprites (border, banner, provision, trinket,
///   rarity); not the power and armor, which change in play and come from the number sheet;
/// - the inspect view's portrait (ADR 0055): the artwork front with its power and armor now, in
///   the card database's digits where the card database stacks them, the power tinted above or below its printed
///   value;
/// - a premium card's overlay (ADR 0072): the artwork front's frame sprites without the art, which
///   its video plays under;
/// - a premium card's portrait overlay (ADR 0073): the portrait without the art, over the inspect
///   stream;
/// - [CardStyle#ARTWORK] back: the faction's card back;
/// - the number sheet (ADR 0053): the card database's power digits 0 to 20 on one layer, the armor digits
///   on another, the armor's shield icon on a third; each digit in a cell that holds what lands in
///   its box on a face, inside a gutter as wide as the layer allows;
/// - the digit sheet of the board's signs (ADR 0056): 0 to 9 in tavern's number font (`gnum.ttf`
///   from the dump, else Goldberry's Inter SemiBold), white, three to a row. Its font is made for
///   each use, on the thread that composes or measures, since a font belongs to its thread.
///
/// A simple face is the card shader's own: nothing is composed for it, and names are not on faces
/// (ADR 0053: they show over the hovered card). A card whose art is a placeholder card back takes its
/// still from its premium video's poster (ADR 0025, ADR 0072). Without the dump's art a front shows a
/// dark field;
/// without the baked frame set, no frame and no numbers. The buffers are premultiplied BGRA.
public final class FaceComposer {

    static final int NO_ART = 0xFF2A231D;
    /// The digit sheet's grid: three digits to a row, four rows, and the room kept around each glyph.
    static final int DIGIT_COLUMNS = 3;
    static final int DIGIT_ROWS = 4;
    static final int DIGIT_GUTTER = 10;
    /// A written power's digits (above 20) over the power badge box's height, and their ink at the
    /// printed value (ADR 0120).
    static final double WRITTEN_HEIGHT = 0.6;
    static final int WRITTEN_INK = 0xFFF2EAD8;

    private static final Logger LOG = LoggerFactory.getLogger(FaceComposer.class);

    private final Optional<FaceAssets> assets;
    private final Optional<FrameAtlas> atlas;
    private final Optional<byte[]> numberFont;
    private final IntFunction<Optional<Path>> stills;

    /// A composer over `assets`, or one that draws next to nothing when there are none.
    public FaceComposer(Optional<FaceAssets> assets) {
        this(assets, _ -> Optional.empty());
    }

    /// A composer over `assets`, with the stills of the cards whose art is a placeholder.
    ///
    /// @param stills a card's still in place of its art, by card id; empty for the art
    public FaceComposer(Optional<FaceAssets> assets, IntFunction<Optional<Path>> stills) {
        this.assets = Objects.requireNonNull(assets, "assets");
        this.stills = Objects.requireNonNull(stills, "stills");
        this.atlas = assets.flatMap(FaceAssets::frameAtlas);
        this.numberFont = assets.flatMap(FaceAssets::numberFont).flatMap(FaceComposer::read);
    }

    /// Whether the digits are in tavern's number font rather than the fallback.
    boolean hasNumberFont() {
        return numberFont.isPresent();
    }

    /// Whether the art and the frame set are there, so [CardStyle#ARTWORK] shows them.
    public boolean hasArtwork() {
        return assets.isPresent() && atlas.isPresent();
    }

    /// The face `request` asks for, `width` × `height` pixels, premultiplied BGRA, tightly packed.
    public PixelBuffer compose(FaceRequest request, int width, int height) {
        var buffer = PixelBuffer.allocate(new PhysicalSize(width, height), PixelFormat.BGRA32_PREMULTIPLIED);
        var frame = Frame.over(buffer, DisplayScale.ONE, 0);
        try {
            frame.fill(0);
            double sx = width / (double) FrameKeys.CARD_WIDTH;
            double sy = height / (double) FrameKeys.CARD_HEIGHT;
            switch (request) {
                case FaceRequest.Front front when front.style() == CardStyle.ARTWORK -> artwork(frame, front.def(), width, height);
                case FaceRequest.Front _ -> {
                }
                case FaceRequest.Overlay overlay -> frameOf(frame, overlay.def(), width, height);
                case FaceRequest.Portrait portrait -> {
                    art(frame, portrait.def(), width, height);
                    portraitFrame(frame, portrait.def(), portrait.marks(), width, height);
                }
                case FaceRequest.PortraitOverlay overlay ->
                        portraitFrame(frame, overlay.def(), overlay.marks(), width, height);
                case FaceRequest.Back back when back.style() == CardStyle.ARTWORK ->
                        sprite(frame, "back." + FrameKeys.key(back.faction()), sx, sy, 0, 0);
                case FaceRequest.Back _ -> {
                }
                case FaceRequest.PowerDigits _ -> digits(frame, "power.", width, height);
                case FaceRequest.ArmorDigits _ -> digits(frame, "armor.", width, height);
                case FaceRequest.ArmorIcon _ -> numberSheet(width, height).ifPresent(sheet ->
                        place(frame, "armor_icon", sheet.icon(), sheet.iconCell(), width, height));
                case FaceRequest.ScoreDigits _ -> scoreDigits(frame, width, height);
            }
        } finally {
            frame.end();
        }
        return buffer;
    }

    /// Where the number sheet's digits and icon go on a face of `width` × `height`, and where they lie
    /// on its layers; empty without the frame set's digits.
    public Optional<NumberSheet> numberSheet(int width, int height) {
        var power = union("power.");
        var armor = union("armor.");
        var icon = atlas.flatMap(found -> found.sprite("armor_icon")).flatMap(FaceComposer::cardRect);
        if (power.isEmpty() || armor.isEmpty() || icon.isEmpty()) {
            return Optional.empty();
        }
        int cellWidth = (int) Math.ceil(Math.max(power.get().width(), armor.get().width()) * width / (double) FrameKeys.CARD_WIDTH);
        int cellHeight = (int) Math.ceil(Math.max(power.get().height(), armor.get().height()) * height
                / (double) FrameKeys.CARD_HEIGHT);
        var grid = Grid.widestGutter(width, height, cellWidth, cellHeight);
        int iconWidth = (int) Math.ceil(icon.get().width() * width / (double) FrameKeys.CARD_WIDTH);
        int iconHeight = (int) Math.ceil(icon.get().height() * height / (double) FrameKeys.CARD_HEIGHT);
        if (grid.isEmpty() || iconWidth > width || iconHeight > height) {
            return Optional.empty();
        }
        var g = grid.get();
        var stride = new NumberSheet.Box(0, 0, g.strideX() / (float) width, g.strideY() / (float) height);
        var gutter = new NumberSheet.Box(0, 0, g.gutterX() / (float) width, g.gutterY() / (float) height);
        int iconLeft = (width - iconWidth) / 2;
        int iconTop = (height - iconHeight) / 2;
        var iconCell = new NumberSheet.Box(iconLeft / (float) width, iconTop / (float) height,
                (iconLeft + iconWidth) / (float) width, (iconTop + iconHeight) / (float) height);
        return Optional.of(new NumberSheet(FaceKey.powerDigits().code(), FaceKey.armorDigits().code(),
                FaceKey.armorIcon().code(), g.columns(), stride, gutter, onFace(power.get()), onFace(armor.get()),
                onFace(icon.get()), iconCell));
    }

    private void artwork(Frame frame, CardDef def, int width, int height) {
        art(frame, def, width, height);
        frameOf(frame, def, width, height);
    }

    /// The frame sprites of `def`'s front, over whatever `frame` holds.
    private void frameOf(Frame frame, CardDef def, int width, int height) {
        double sx = width / (double) FrameKeys.CARD_WIDTH;
        double sy = height / (double) FrameKeys.CARD_HEIGHT;
        for (var key : sprites(def)) {
            sprite(frame, key, sx, sy, 0, 0);
        }
    }

    /// The artwork front's frame with the numbers it has now, over whatever `frame` holds. A power
    /// the card database has no digits for (above 20) is written in the number font inside the power badge,
    /// as the card shader writes it on the board (ADR 0120); an armor above 20 is left out, for the
    /// view to paint.
    private void portraitFrame(Frame frame, CardDef def, PortraitMarks marks, int width, int height) {
        double sx = width / (double) FrameKeys.CARD_WIDTH;
        double sy = height / (double) FrameKeys.CARD_HEIGHT;
        for (var key : sprites(def, marks)) {
            if (key.startsWith("power.") && marks.power() > NumberSheet.LARGEST) {
                writtenPower(frame, marks.power(), marks.tint().orElse(WRITTEN_INK), width, height);
            } else if (key.startsWith("power.") && marks.tint().isPresent()) {
                tinted(frame, key, marks.tint().getAsInt(), width, height);
            } else {
                sprite(frame, key, sx, sy, 0, 0);
            }
        }
    }

    /// `power` in the number font in `argb`, its digits' ink [#WRITTEN_HEIGHT] of the power badge's
    /// box high, centred on it and narrowed to its width.
    private void writtenPower(Frame frame, int power, int argb, int width, int height) {
        var box = union("power.");
        if (box.isEmpty()) {
            return;
        }
        double left = box.get().x() * width / (double) FrameKeys.CARD_WIDTH;
        double top = box.get().y() * height / (double) FrameKeys.CARD_HEIGHT;
        double boxWidth = box.get().width() * width / (double) FrameKeys.CARD_WIDTH;
        double boxHeight = box.get().height() * height / (double) FrameKeys.CARD_HEIGHT;
        var text = Integer.toString(power);
        double size;
        try (var probe = font(100)) {
            var ink = ink(probe);
            size = 100 * Math.min(boxHeight * WRITTEN_HEIGHT / ink.height(), boxWidth / probe.widthOf(text));
        }
        try (var font = font(size)) {
            var ink = ink(font);
            double x = left + (boxWidth - font.widthOf(text)) / 2;
            double baseline = top + (boxHeight - ink.height()) / 2 + ink.above();
            font.draw(frame, x, baseline, text, argb);
        }
    }

    private void art(Frame frame, CardDef def, int width, int height) {
        var art = stills.apply(def.id()).or(() -> assets.flatMap(found -> found.art(def.artId())));
        if (art.isPresent()) {
            frame.drawImage(Image.decode(art.get()).scaled(width, height), 0, 0);
        } else {
            frame.fillRect(0, 0, width, height, NO_ART);
        }
    }

    /// The sprite `key` recoloured by `argb` ([DigitTint]): drawn on a layer of its own, tinted
    /// there, and laid over `frame`.
    private void tinted(Frame frame, String key, int argb, int width, int height) {
        var layer = PixelBuffer.allocate(new PhysicalSize(width, height), PixelFormat.BGRA32_PREMULTIPLIED);
        var over = Frame.over(layer, DisplayScale.ONE, 0);
        try {
            over.fill(0);
            sprite(over, key, width / (double) FrameKeys.CARD_WIDTH, height / (double) FrameKeys.CARD_HEIGHT, 0, 0);
        } finally {
            over.end();
        }
        DigitTint.apply(layer, argb);
        frame.drawImage(Image.of(layer), 0, 0);
    }

    /// The frame sprites of `def`'s face, bottom to top, without the numbers that change in play.
    List<String> sprites(CardDef def) {
        return sprites(def, PortraitMarks.PRINTED);
    }

    /// The frame sprites of `def`'s face with `marks`' power and armor, bottom to top in the card database's
    /// layer order.
    List<String> sprites(CardDef def, PortraitMarks marks) {
        var leader = def.type() == CardType.LEADER_ABILITY;
        var icon = leader && atlas.flatMap(found -> found.sprite("ability_icon." + def.id())).isPresent()
                ? Optional.of(Integer.toString(def.id())) : Optional.<String>empty();
        var sample = new FaceSample(def.faction(), def.type(), def.color(), def.rarity(), Math.max(0, marks.power()),
                marks.armor(), def.provision(), icon);
        var keys = new ArrayList<String>();
        for (var key : sample.sprites()) {
            if (!key.startsWith("power.") || marks.power() != PortraitMarks.NONE) {
                keys.add(key);
            }
        }
        return keys;
    }

    /// A grid of [NumberSheet#CELLS] cells on a layer, in pixels: how many to a row, the stride, and
    /// the gutter around each cell's inside.
    record Grid(int columns, int strideX, int strideY, int gutterX, int gutterY) {

        /// The grid of `cellWidth` × `cellHeight` cells on a `width` × `height` layer whose narrowest
        /// gutter is widest; empty when none fits.
        static Optional<Grid> widestGutter(int width, int height, int cellWidth, int cellHeight) {
            Grid best = null;
            for (int columns = 1; columns <= width / cellWidth; columns++) {
                int rows = (NumberSheet.CELLS + columns - 1) / columns;
                if (rows * cellHeight > height) {
                    continue;
                }
                int strideX = width / columns;
                int strideY = height / rows;
                var grid = new Grid(columns, strideX, strideY, (strideX - cellWidth) / 2, (strideY - cellHeight) / 2);
                if (best == null || grid.narrowest() > best.narrowest()) {
                    best = grid;
                }
            }
            return Optional.ofNullable(best);
        }

        int narrowest() {
            return Math.min(gutterX, gutterY);
        }
    }

    /// The digits `prefix` 0 to 20 (`power.`, `armor.`), each in its cell of the sheet.
    private void digits(Frame frame, String prefix, int width, int height) {
        var sheet = numberSheet(width, height);
        if (sheet.isEmpty()) {
            return;
        }
        var box = prefix.equals("power.") ? sheet.get().power() : sheet.get().armor();
        for (int number = 0; number <= NumberSheet.LARGEST; number++) {
            place(frame, prefix + number, box, sheet.get().cellOf(number), width, height);
        }
    }

    /// Draws sprite `key` so that what lands in `box` on a face lands in `cell` of the layer.
    private void place(Frame frame, String key, NumberSheet.Box box, NumberSheet.Box cell, int width, int height) {
        double sx = width / (double) FrameKeys.CARD_WIDTH;
        double sy = height / (double) FrameKeys.CARD_HEIGHT;
        sprite(frame, key, sx, sy, (cell.u0() - box.u0()) * width, (cell.v0() - box.v0()) * height);
    }

    /// Draws the sprite `key` scaled by `sx` × `sy` from card space and moved by `dx, dy`, if the
    /// frame set has it.
    private void sprite(Frame frame, String key, double sx, double sy, double dx, double dy) {
        atlas.ifPresent(found -> found.sprite(key).ifPresent(sprite -> draw(frame, found, sprite, sx, sy, dx, dy)));
    }

    private static void draw(Frame frame, FrameAtlas atlas, BakedSprite sprite, double sx, double sy, double dx,
                             double dy) {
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
            frame.drawImage(page, new PhysicalRect(x0, y0, x1 - x0, y1 - y0), dx + to.x() * sx, dy + to.y() * sy,
                    to.width() * sx, to.height() * sy, 1);
        }
    }

    /// The card-space rectangle holding every `prefix` sprite 0 to 20.
    private Optional<Rect> union(String prefix) {
        Rect out = null;
        for (int number = 0; number <= NumberSheet.LARGEST; number++) {
            var key = prefix + number;
            var rect = atlas.flatMap(found -> found.sprite(key)).flatMap(FaceComposer::cardRect);
            if (rect.isEmpty()) {
                return Optional.empty();
            }
            var r = rect.get();
            out = out == null ? r : new Rect(Math.min(out.x(), r.x()), Math.min(out.y(), r.y()),
                    Math.max(out.right(), r.right()) - Math.min(out.x(), r.x()),
                    Math.max(out.bottom(), r.bottom()) - Math.min(out.y(), r.y()));
        }
        return Optional.ofNullable(out);
    }

    /// The card-space rectangle of a sprite's pieces together.
    private static Optional<Rect> cardRect(BakedSprite sprite) {
        Rect out = null;
        for (var piece : sprite.pieces()) {
            if (piece.card().isEmpty()) {
                continue;
            }
            var r = piece.card().get();
            out = out == null ? r : new Rect(Math.min(out.x(), r.x()), Math.min(out.y(), r.y()),
                    Math.max(out.right(), r.right()) - Math.min(out.x(), r.x()),
                    Math.max(out.bottom(), r.bottom()) - Math.min(out.y(), r.y()));
        }
        return Optional.ofNullable(out);
    }

    /// A card-space rectangle as a box of the face.
    private static NumberSheet.Box onFace(Rect rect) {
        return new NumberSheet.Box(rect.x() / (float) FrameKeys.CARD_WIDTH, rect.y() / (float) FrameKeys.CARD_HEIGHT,
                rect.right() / (float) FrameKeys.CARD_WIDTH, rect.bottom() / (float) FrameKeys.CARD_HEIGHT);
    }

    /// The face cache's size, for callers that only need the sheet's geometry.
    public Optional<NumberSheet> numberSheet() {
        return numberSheet(FaceImage.WIDTH, FaceImage.HEIGHT);
    }

    /// Where the digit sheet's glyphs lie on a layer of the face cache's size.
    public DigitSheet digitSheet() {
        return digitSheet(FaceImage.WIDTH, FaceImage.HEIGHT);
    }

    /// Where the digit sheet's glyphs lie on a `width` × `height` layer: each digit centred in its
    /// cell of the [#DIGIT_COLUMNS] × [#DIGIT_ROWS] grid, from its pen position to its advance across
    /// and from the top of the digits' ink to its bottom down, the font as large as the cells allow
    /// inside their gutters.
    public DigitSheet digitSheet(int width, int height) {
        var cells = digitCells(width, height);
        var glyphs = new ArrayList<DigitSheet.Glyph>(10);
        for (var cell : cells) {
            glyphs.add(new DigitSheet.Glyph(new NumberSheet.Box((float) (cell.left() / width),
                    (float) (cell.top() / height), (float) ((cell.left() + cell.advance()) / width),
                    (float) ((cell.top() + cell.inkHeight()) / height)), (float) (cell.advance() / cell.inkHeight())));
        }
        return new DigitSheet(FaceKey.scoreDigits().code(), glyphs);
    }

    /// One digit's place on the sheet, in pixels, and the font size that puts it there.
    private record DigitCell(double left, double top, double advance, double inkHeight, double baseline, double size) {
    }

    /// How far the digits' ink reaches above and below the baseline, in pixels.
    record Ink(double above, double below) {

        double height() {
            return above + below;
        }
    }

    private List<DigitCell> digitCells(int width, int height) {
        double strideX = width / (double) DIGIT_COLUMNS;
        double strideY = height / (double) DIGIT_ROWS;
        double size;
        try (var probe = font(100)) {
            double widest = 0;
            for (int digit = 0; digit <= 9; digit++) {
                widest = Math.max(widest, probe.widthOf(Integer.toString(digit)));
            }
            size = 100 * Math.min((strideY - 2 * DIGIT_GUTTER) / ink(probe).height(), (strideX - 2 * DIGIT_GUTTER) / widest);
        }
        var cells = new ArrayList<DigitCell>(10);
        try (var font = font(size)) {
            var ink = ink(font);
            for (int digit = 0; digit <= 9; digit++) {
                double advance = font.widthOf(Integer.toString(digit));
                double left = (digit % DIGIT_COLUMNS) * strideX + (strideX - advance) / 2;
                double top = (digit / DIGIT_COLUMNS) * strideY + (strideY - ink.height()) / 2;
                cells.add(new DigitCell(left, top, advance, ink.height(), top + ink.above(), size));
            }
        }
        return cells;
    }

    /// The digits' ink in `font`: all ten drawn on a scratch layer, its rows with any ink found.
    static Ink ink(Font font) {
        int width = (int) Math.ceil(font.widthOf("0123456789") + 4);
        int height = (int) Math.ceil(2.5 * font.size());
        double baseline = 1.5 * font.size();
        var buffer = PixelBuffer.allocate(new PhysicalSize(width, height), PixelFormat.BGRA32_PREMULTIPLIED);
        var frame = Frame.over(buffer, DisplayScale.ONE, 0);
        try {
            frame.fill(0);
            font.draw(frame, 2, baseline, "0123456789", 0xFFFFFFFF);
        } finally {
            frame.end();
        }
        int top = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((buffer.pixels().get(y * buffer.stride() + x * 4 + 3) & 0xFF) > 0) {
                    top = top < 0 ? y : top;
                    bottom = y;
                    break;
                }
            }
        }
        if (top < 0) {
            return new Ink(font.ascent(), font.descent());
        }
        return new Ink(baseline - top, bottom + 1 - baseline);
    }

    /// The digits 0 to 9, white, each in its cell.
    private void scoreDigits(Frame frame, int width, int height) {
        var cells = digitCells(width, height);
        try (var font = font(cells.getFirst().size())) {
            for (int digit = 0; digit <= 9; digit++) {
                var cell = cells.get(digit);
                font.draw(frame, cell.left(), cell.baseline(), Integer.toString(digit), 0xFFFFFFFF);
            }
        }
    }

    /// The number font at `size`, made for this thread.
    private Font font(double size) {
        return numberFont.map(bytes -> Font.of(bytes, size)).orElseGet(() -> Font.bundled(BundledFont.UI_STRONG, size));
    }

    private static Optional<byte[]> read(Path file) {
        try {
            return Optional.of(Files.readAllBytes(file));
        } catch (IOException e) {
            LOG.warn("cannot read the number font {}: {}; the signs' digits use Inter", file, e.getMessage());
            return Optional.empty();
        }
    }
}
