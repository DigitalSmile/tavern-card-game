package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.tavern.app.theme.kit.KitPlate;
import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.sign.SignArrangement;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/// What the coin does now (ADR 0125), written on a small plate just right of it, where the table
/// is bare (the crowns lie above and below it): a click's command (Done, End turn, Skip) and "Hold to
/// pass", a line each. The plate shares the coin's pointer actions. Its painter reports the actual
/// text and padding bounds after fitting them to the window. With the owner's UI kit the plate is the kit's
/// small plaque (ADR 0164), a little faded at rest and whole under the pointer.
///
/// @param camera  the board camera
/// @param lines   the caption's lines; nothing is drawn while there are none
/// @param hovered whether the pointer is on the coin or its caption
/// @param inks    the plate's colours
/// @param plaque  the kit's plaque, or none for the plate drawn from colours
/// @param located receives the painted rectangle in canvas coordinates, empty while the caption is hidden
public record CoinCaption(Supplier<Camera> camera, Supplier<List<String>> lines, BooleanSupplier hovered,
                          Inks inks, Optional<KitPlate> plaque, BiConsumer<LogicalSize, LogicalRect> located)
        implements StyledPainter {

    static final LogicalRect EMPTY = LogicalRect.of(0, 0, 0, 0);

    /// How far right of the coin's centre the plate's left edge stands, in coin radii.
    static final float BESIDE = 1.5f;
    /// The kit plaque's opacity at rest; under the pointer it is drawn whole.
    static final double PLAQUE_AT_REST = 0.88;

    /// The plate's colours, ARGB: its fill, its edge and ink at rest and under the pointer.
    public record Inks(int plate, int edge, int text, int edgeHovered, int textHovered) {

        /// Dark leather, worn gold, cream; the bright gold under the pointer (design system 1.1).
        public static final Inks DEFAULT = new Inks(0xD8140E0A, 0xFF8A6D3B, 0xFFECDCB0, 0xFFF7D761, 0xFFFFF2C8);
    }

    public CoinCaption {
        Objects.requireNonNull(camera, "camera");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(hovered, "hovered");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(plaque, "plaque");
        Objects.requireNonNull(located, "located");
    }

    public CoinCaption(Supplier<Camera> camera, Supplier<List<String>> lines, BooleanSupplier hovered,
                       Inks inks, Optional<KitPlate> plaque) {
        this(camera, lines, hovered, inks, plaque, (_, _) -> {});
    }

    /// A caption on a plate drawn from colours.
    public CoinCaption(Supplier<Camera> camera, Supplier<List<String>> lines, BooleanSupplier hovered, Inks inks) {
        this(camera, lines, hovered, inks, Optional.empty());
    }

    /// Where the plate's left middle goes on a view of `aspect`, as fractions; empty with no lines.
    public Optional<Vec3> anchor(double aspect) {
        return lines.get().isEmpty() ? Optional.empty() : Optional.of(anchorPosition(aspect));
    }

    private Vec3 anchorPosition(double aspect) {
        var beside = SignArrangement.coinAt().plus(new Vec3(SignArrangement.coinRadius() * BESIDE, 0, 0));
        return camera.get().screen(beside, aspect);
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        var text = lines.get();
        if (size.isEmpty() || text.isEmpty()) {
            located.accept(size, EMPTY);
            return;
        }
        var anchor = anchorPosition(size.width() / (double) size.height());
        try (var font = Font.on(style.font().face(), Math.max(13, size.height() * 0.017))) {
            double widest = text.stream().mapToDouble(font::widthOf).max().orElse(0);
            double pad = font.size() * 0.55;
            double leading = font.size() * 1.3;
            double width = widest + 2 * pad;
            double height = leading * text.size() + pad;
            double x = Math.min(anchor.x() * size.width(), size.width() - width - 4);
            double y = anchor.y() * size.height() - height / 2;
            located.accept(size, LogicalRect.of((float) x, (float) y, (float) width, (float) height));
            boolean over = hovered.getAsBoolean();
            boolean kit = plaque.map(found -> found.draw(frame, x, y, width, height, BoardPlates.framing(found, pad),
                    over ? 1 : PLAQUE_AT_REST)).orElse(false);
            if (!kit) {
                var plate = Path.roundRect(x, y, width, height, font.size() * 0.4);
                frame.fillPath(plate, inks.plate());
                frame.strokePath(plate, Stroke.of(over ? 2 : 1), over ? inks.edgeHovered() : inks.edge());
            }
            double baseline = y + pad / 2 + (leading + font.ascent() - font.descent()) / 2;
            for (var line : text) {
                font.draw(frame, x + (width - font.widthOf(line)) / 2, baseline, line,
                        over ? inks.textHovered() : inks.text());
                baseline += leading;
            }
        }
    }
}
