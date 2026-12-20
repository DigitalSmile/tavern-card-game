package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;

import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;

/// The ring that fills while Space is held to pass (ADR 0091): a dark disc with a faint gold track,
/// a bright gold arc running clockwise from the top as the hold goes on, and the word in the middle.
/// Painted every frame from `progress`, 0 to 1.
public record PassRing(DoubleSupplier progress, String label) implements StyledPainter {

    /// The ring's row, centred over the hand, and its canvas.
    public static final String ROW = "pass-hold";
    public static final String RING = "pass-ring";
    static final int DISC = 0xD8140E0A;
    static final int TRACK = 0x66D6B86C;
    static final int FILL = 0xFFF7D761;
    static final int INK = 0xFFF4E7C0;

    public PassRing {
        Objects.requireNonNull(progress, "progress");
        Objects.requireNonNull(label, "label");
    }

    /// The ring in its row, placed by `match.css`.
    public static Widget of(DoubleSupplier progress, String label) {
        var ring = new Canvas(new PassRing(progress, label), null, Attributes.NONE.id(RING), _ -> true);
        return new Row(List.of(ring), Attributes.NONE.id(ROW));
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        double side = Math.min(size.width(), size.height());
        if (side <= 0) {
            return;
        }
        double cx = size.width() / 2;
        double cy = size.height() / 2;
        double width = Math.max(4, side * 0.07);
        double radius = side / 2 - width;
        frame.fillPath(Path.circle(cx, cy, radius + width / 2), DISC);
        frame.strokePath(Path.circle(cx, cy, radius), Stroke.round(width * 0.6), TRACK);
        double done = Math.clamp(progress.getAsDouble(), 0, 1);
        if (done > 0) {
            frame.strokePath(Path.arc(cx, cy, radius, -Math.PI / 2, 2 * Math.PI * done), Stroke.round(width), FILL);
        }
        try (var font = Font.on(style.font().face(), side * 0.2)) {
            double textWidth = font.widthOf(label);
            font.draw(frame, cx - textWidth / 2, cy + (font.ascent() - font.descent()) / 2, label, INK);
        }
    }
}
