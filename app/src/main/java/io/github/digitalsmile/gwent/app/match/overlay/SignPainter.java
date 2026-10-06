package io.github.digitalsmile.gwent.app.match.overlay;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Crown;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Diamond;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Label;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Oval;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Plate;
import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.app.match.view.Scoreboard;
import io.github.digitalsmile.gwent.app.match.view.Tally;
import io.github.digitalsmile.gwent.render.scene.BoardScene;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/// The board's signs (ADR 0046) painted over the scene on a Goldberry `canvas`, every frame: the
/// [SignLayout] of the board shown now, drawn shape by shape. Like the card numbers (`CardLabels`
/// in the screen package) it handles no pointer, so clicks reach the scene, and it stands in for
/// the 3D scores, crowns and coin the design system wants once the blockout board exists.
///
/// @param scene   the scene: its camera pins row totals and pile counts to the board
/// @param views   the cards' views shown now: the scores are their sum
/// @param board   the scoreboard shown now
/// @param moment  the announcements now
/// @param viewer  the seat the table is seen from
/// @param texts   the current language's texts (ADR 0048)
public record SignPainter(Supplier<BoardScene> scene, Supplier<Map<Integer, CardView>> views,
                          Supplier<Scoreboard> board, Supplier<Moment> moment, OverlayInks inks, int viewer,
                          Supplier<Texts> texts)
        implements StyledPainter {

    public SignPainter {
        Objects.requireNonNull(scene, "scene");
        Objects.requireNonNull(views, "views");
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(texts, "texts");
    }

    /// The signs of a view of `width` × `height` pixels.
    public List<Sign> signs(double width, double height) {
        double aspect = width / height;
        var camera = scene.get().camera();
        return SignLayout.of(width, height, point -> camera.screen(point, aspect), board.get(),
                Tally.of(views.get(), viewer), moment.get(), inks, texts.get().get(Msg.PASSED));
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        if (size.width() <= 0 || size.height() <= 0) {
            return;
        }
        for (var sign : signs(size.width(), size.height())) {
            switch (sign) {
                case Oval oval -> {
                    var path = Path.ellipse(oval.x(), oval.y(), oval.rx(), oval.ry());
                    frame.fillPath(path, oval.fill());
                    if (oval.rimWidth() > 0) {
                        frame.strokePath(path, Stroke.of(oval.rimWidth()), oval.rim());
                    }
                }
                case Plate plate -> {
                    var path = Path.roundRect(plate.x() - plate.width() / 2, plate.y() - plate.height() / 2,
                            plate.width(), plate.height(), plate.radius());
                    frame.fillPath(path, plate.fill());
                    if (plate.edgeWidth() > 0) {
                        frame.strokePath(path, Stroke.of(plate.edgeWidth()), plate.edge());
                    }
                }
                case Crown crown -> crown(frame, crown);
                case Diamond diamond -> {
                    double h = diamond.size() / 2;
                    var path = Path.builder().moveTo(diamond.x(), diamond.y() - h).lineTo(diamond.x() + h, diamond.y())
                            .lineTo(diamond.x(), diamond.y() + h).lineTo(diamond.x() - h, diamond.y()).close().build();
                    frame.fillPath(path, diamond.fill());
                    frame.strokePath(path, Stroke.of(Math.max(1, diamond.size() / 24)), diamond.edge());
                }
                case Label label -> {
                    var font = Font.on(style.font().face(), label.size());
                    double width = font.widthOf(label.text());
                    font.draw(frame, label.x() - width / 2, label.y() + (font.ascent() - font.descent()) / 2,
                            label.text(), label.ink());
                }
            }
        }
    }

    /// Three points over a band, the middle one with the gem under it.
    private static void crown(Frame frame, Crown crown) {
        double w = crown.size();
        double h = w * 0.8;
        double x = crown.x();
        double y = crown.y();
        var body = Path.builder()
                .moveTo(x - w / 2, y + h / 2)
                .lineTo(x - w / 2, y - h / 2)
                .lineTo(x - w / 4, y - h * 0.05)
                .lineTo(x, y - h / 2)
                .lineTo(x + w / 4, y - h * 0.05)
                .lineTo(x + w / 2, y - h / 2)
                .lineTo(x + w / 2, y + h / 2)
                .close().build();
        frame.fillPath(body, crown.fill());
        frame.fillPath(Path.rect(x - w / 2, y + h * 0.3, w, h * 0.2), crown.shade());
        frame.fillPath(Path.circle(x, y + h * 0.12, w * 0.12), crown.gem());
    }
}
