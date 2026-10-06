package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.board.HudPanel;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
import io.github.digitalsmile.gwent.faces.layout.FrameKeys;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The inspect view (ADR 0050): the card whole on a scrim that stops the pointer. At the left its
/// artwork face at twice the board's resolution, with its current power (in the boosted or damaged
/// colour) and armor on the badges; at the right its name, kind, categories and place, its ability,
/// what its keywords mean, what is on it now, and its flavour. Placed by `match.css`.
public final class InspectView {

    public static final String SCRIM = "inspect-scrim";
    public static final String PANEL = "inspect-panel";
    public static final String FACE = "inspect-face";
    public static final String TEXT = "inspect-text";
    public static final String CLOSE = "inspect-close";

    /// Where the power and armor badges are on a face, in fractions of it: 171 card-space pixels in
    /// from the top corners (`CardLabels`' badge, 0.12 card units).
    static final double BADGE_X = 171.0 / FrameKeys.CARD_WIDTH;
    static final double BADGE_Y = 171.0 / FrameKeys.CARD_HEIGHT;

    private InspectView() {
    }

    /// The view of `details`, its face once `portrait` has arrived.
    public static Widget of(CardDetails details, Optional<Image> portrait, Texts texts, LabelInks inks, Runnable close) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(details.name(), Attributes.NONE.classes("inspect-name")));
        lines.add(new Text(details.kind(), Attributes.NONE.classes("inspect-kind")));
        if (!details.categories().isEmpty()) {
            lines.add(new Text(details.categories(), Attributes.NONE.classes("inspect-categories")));
        }
        lines.add(new Text(details.where(), Attributes.NONE.classes("inspect-where")));
        if (!details.ability().isEmpty()) {
            lines.add(new Text(details.ability(), Attributes.NONE.classes("inspect-ability")));
        }
        if (!details.keywords().isEmpty()) {
            lines.add(new Text(texts.get(Msg.INSPECT_KEYWORDS), Attributes.NONE.classes("inspect-heading")));
            details.keywords().forEach(keyword -> lines.add(explained(keyword)));
        }
        lines.add(new Text(texts.get(Msg.INSPECT_EFFECTS), Attributes.NONE.classes("inspect-heading")));
        if (details.effects().isEmpty()) {
            lines.add(new Text(texts.get(Msg.INSPECT_NO_EFFECTS), Attributes.NONE.classes("inspect-line")));
        }
        details.effects().forEach(effect -> lines.add(explained(effect)));
        if (!details.flavor().isEmpty()) {
            lines.add(new Text(details.flavor(), Attributes.NONE.classes("inspect-flavor")));
        }
        lines.add(new Button(texts.get(Msg.MENU_CLOSE), close).withAttributes(Attributes.NONE.id(CLOSE)));
        var face = new Canvas(new Portrait(portrait, details.stats(), inks), null, Attributes.NONE.id(FACE));
        var panel = new Row(List.of(face, new Column(lines, Attributes.NONE.id(TEXT))), Attributes.NONE.id(PANEL));
        return new HudPanel(List.of(panel), Attributes.NONE.id(SCRIM));
    }

    /// `Title: text`, the title strong; either alone when the other is empty.
    static Widget explained(CardDetails.Explained explained) {
        var text = explained.title().isEmpty() ? explained.text()
                : explained.text().isEmpty() ? explained.title() : explained.title() + ": " + explained.text();
        return new Text(text, Attributes.NONE.classes(explained.text().isEmpty() ? "inspect-effect" : "inspect-line"));
    }

    /// The face, fitted into the canvas, with the numbers that change in play on its badges.
    record Portrait(Optional<Image> image, CardDetails.Stats stats, LabelInks inks) implements StyledPainter {

        Portrait {
            Objects.requireNonNull(image, "image");
            Objects.requireNonNull(stats, "stats");
            Objects.requireNonNull(inks, "inks");
        }

        @Override
        public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
            if (size.width() <= 0 || size.height() <= 0) {
                return;
            }
            double aspect = FrameKeys.CARD_WIDTH / (double) FrameKeys.CARD_HEIGHT;
            double h = Math.min(size.height(), size.width() / aspect);
            double w = h * aspect;
            double x = (size.width() - w) / 2;
            double y = (size.height() - h) / 2;
            if (image.isEmpty()) {
                frame.fillPath(Path.roundRect(x, y, w, h, w * 0.045), 0xFF2A231D);
                return;
            }
            frame.drawImage(image.get(), x, y, w, h);
            var font = Font.on(style.font().face(), w * 0.1);
            if (stats.unit()) {
                badge(frame, font, x + BADGE_X * w, y + BADGE_Y * h, Integer.toString(stats.power()),
                        inks.power(stats.powerDelta()));
            }
            if (stats.armor() > 0) {
                badge(frame, font, x + (1 - BADGE_X) * w, y + BADGE_Y * h, Integer.toString(stats.armor()), inks.armor());
            }
        }

        private void badge(Frame frame, Font font, double cx, double cy, String text, int ink) {
            double radius = font.size() * 0.72;
            frame.fillPath(Path.circle(cx, cy, radius), inks.disc());
            font.draw(frame, cx - font.widthOf(text) / 2, cy + (font.ascent() - font.descent()) / 2, text, ink);
        }
    }
}
