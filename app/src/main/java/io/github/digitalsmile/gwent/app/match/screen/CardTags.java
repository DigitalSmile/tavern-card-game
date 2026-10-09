package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;

import java.util.Objects;

/// The hovered card's name in a plate just above it (ADR 0053) and its ability in a box just below
/// it ([AbilityBox], ADR 0124), as [CardLabels] places them, on a canvas of their own so that they
/// are drawn in the game's text face while the numbers keep Inter (ADR 0132).
///
/// @param labels where the tags go, and in which colours
public record CardTags(CardLabels labels) implements StyledPainter {

    public CardTags {
        Objects.requireNonNull(labels, "labels");
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        if (size.width() <= 0 || size.height() <= 0) {
            return;
        }
        double aspect = size.width() / (double) size.height();
        var inks = labels.inks();
        labels.nameTag(aspect).ifPresent(tag -> {
            var plate = Font.on(style.font().face(), Math.max(15, size.height() * 0.022));
            double width = plate.widthOf(tag.name());
            double pad = plate.size() * 0.6;
            double height = plate.size() * 1.5;
            double x = Math.clamp(tag.fx() * size.width() - width / 2 - pad, 4, size.width() - width - 2 * pad - 4);
            double y = Math.max(4, tag.fy() * size.height() - height - plate.size() * 0.3);
            frame.fillPath(Path.roundRect(x, y, width + 2 * pad, height, height / 3), inks.disc());
            plate.draw(frame, x + pad, y + (height + plate.ascent() - plate.descent()) / 2, tag.name(), inks.power(0));
        });
        labels.abilityTag(aspect).ifPresent(tag -> {
            var box = CardLabels.abilityBox(tag, size.width(), size.height(),
                    (text, at) -> Font.on(style.font().face(), at).widthOf(text));
            frame.fillPath(Path.roundRect(box.left(), box.top(), box.width(), box.height(), box.pad()), inks.disc());
            var text = Font.on(style.font().face(), box.size());
            double baseline = box.top() + box.pad() + text.ascent();
            for (var line : box.lines()) {
                text.draw(frame, box.left() + box.pad(), baseline, line, inks.power(0));
                baseline += box.size() * AbilityBox.LEADING;
            }
        });
    }
}
