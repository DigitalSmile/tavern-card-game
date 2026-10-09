package io.github.digitalsmile.gwent.app.loading;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalSize;

import java.util.Objects;
import java.util.function.DoubleSupplier;

/// The loading screen's mark (ADR 0092): a gold arc turning round a faint track, painted every frame
/// from the clock. The bar and the count under it are the toolkit's widgets since ADR 0128.
///
/// @param seconds the clock the arc turns by
public record LoadingMark(DoubleSupplier seconds) implements StyledPainter {

    /// Turns a second.
    static final double TURNS = 0.8;
    static final int TRACK = 0x40D6B86C;
    static final int GOLD = 0xFFF7D761;

    public LoadingMark {
        Objects.requireNonNull(seconds, "seconds");
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        double width = size.width();
        double height = size.height();
        if (width <= 0 || height <= 0) {
            return;
        }
        double cx = width / 2;
        double cy = height / 2;
        double radius = Math.min(width, height) * 0.4;
        double line = Math.max(3, radius * 0.12);
        frame.strokePath(Path.circle(cx, cy, radius), Stroke.round(line), TRACK);
        double start = 2 * Math.PI * TURNS * seconds.getAsDouble();
        frame.strokePath(Path.arc(cx, cy, radius, start, Math.PI * 0.6), Stroke.round(line), GOLD);
    }
}
