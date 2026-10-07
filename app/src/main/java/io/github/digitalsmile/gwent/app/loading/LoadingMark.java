package io.github.digitalsmile.gwent.app.loading;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;

import java.util.Objects;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/// The loading screen's picture (ADR 0092): a gold arc turning round a faint track, the bar under it
/// filling as the cards are made, and the count. Painted every frame from the clock and the preload.
///
/// @param seconds  the clock the arc turns by
/// @param fraction how far the preload has come, 0 to 1
/// @param caption  what is being done, with the count
public record LoadingMark(DoubleSupplier seconds, DoubleSupplier fraction, Supplier<String> caption)
        implements StyledPainter {

    /// Turns a second.
    static final double TURNS = 0.8;
    static final int TRACK = 0x40D6B86C;
    static final int GOLD = 0xFFF7D761;
    static final int BAR = 0x33D6B86C;
    static final int INK = 0xFFD8C078;

    public LoadingMark {
        Objects.requireNonNull(seconds, "seconds");
        Objects.requireNonNull(fraction, "fraction");
        Objects.requireNonNull(caption, "caption");
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        double width = size.width();
        double height = size.height();
        if (width <= 0 || height <= 0) {
            return;
        }
        double cx = width / 2;
        double radius = Math.min(width, height) * 0.22;
        double cy = radius + 6;
        double line = Math.max(3, radius * 0.12);
        frame.strokePath(Path.circle(cx, cy, radius), Stroke.round(line), TRACK);
        double start = 2 * Math.PI * TURNS * seconds.getAsDouble();
        frame.strokePath(Path.arc(cx, cy, radius, start, Math.PI * 0.6), Stroke.round(line), GOLD);

        double barTop = cy + radius + 28;
        double barWidth = width * 0.8;
        double barLeft = (width - barWidth) / 2;
        double barHeight = 6;
        frame.fillPath(Path.roundRect(barLeft, barTop, barWidth, barHeight, barHeight / 2), BAR);
        double done = Math.clamp(fraction.getAsDouble(), 0, 1);
        if (done > 0) {
            frame.fillPath(Path.roundRect(barLeft, barTop, barWidth * done, barHeight, barHeight / 2), GOLD);
        }
        var font = Font.on(style.font().face(), 16);
        var text = caption.get();
        font.draw(frame, cx - font.widthOf(text) / 2, barTop + barHeight + 14 + font.ascent(), text, INK);
    }
}
