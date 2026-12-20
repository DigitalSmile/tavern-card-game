package io.github.digitalsmile.tavern.app.match.overlay;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.overlay.Sign.Label;
import io.github.digitalsmile.tavern.app.match.overlay.Sign.Plate;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/// The board's flat signs (ADR 0046, ADR 0056) painted over the scene on a Goldberry `canvas`,
/// every frame: the [SignLayout] of the board shown now, drawn shape by shape. Like the card numbers
/// (`CardLabels` in the screen package) it handles no pointer, so clicks reach the scene. The
/// scores, crowns, coin and counts are the scene's props ([SignModel]).
///
/// @param board   the scoreboard shown now
/// @param moment  the announcements now
/// @param texts   the current language's texts (ADR 0048)
public record SignPainter(Supplier<Scoreboard> board, Supplier<Moment> moment, OverlayInks inks,
                          Supplier<Texts> texts)
        implements StyledPainter {

    public SignPainter {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(texts, "texts");
    }

    /// The signs of a view of `width` × `height` pixels.
    public List<Sign> signs(double width, double height) {
        return SignLayout.of(width, height, board.get(), moment.get(), inks,
                texts.get().get(MatchMsg.PASSED));
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        if (size.width() <= 0 || size.height() <= 0) {
            return;
        }
        for (var sign : signs(size.width(), size.height())) {
            switch (sign) {
                case Plate plate -> {
                    var path = Path.roundRect(plate.x() - plate.width() / 2, plate.y() - plate.height() / 2,
                            plate.width(), plate.height(), plate.radius());
                    frame.fillPath(path, plate.fill());
                    if (plate.edgeWidth() > 0) {
                        frame.strokePath(path, Stroke.of(plate.edgeWidth()), plate.edge());
                    }
                }
                case Label label -> {
                    try (var font = Font.on(style.font().face(), label.size())) {
                        double width = font.widthOf(label.text());
                        font.draw(frame, label.x() - width / 2, label.y() + (font.ascent() - font.descent()) / 2,
                                label.text(), label.ink());
                    }
                }
            }
        }
    }
}
