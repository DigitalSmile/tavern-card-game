package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.media.view.VideoView;
import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.paint.stroke.Stroke;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.core.image.Fit;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.RichText;
import dev.goldberry.widgets.text.Run;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.board.HudPanel;
import io.github.digitalsmile.tavern.app.card.face.PortraitMarks;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.view.Marking;
import io.github.digitalsmile.tavern.app.panel.CloseCross;
import io.github.digitalsmile.tavern.app.premium.VideoReveal;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.faces.layout.FrameKeys;
import io.github.digitalsmile.tavern.render.face.NumberSheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/// The inspect view (ADR 0050): the card whole on a scrim that stops the pointer. At the left its
/// artwork face at twice the board's resolution, with its current power (in the boosted or damaged
/// colour) and armor in the card database's digits, composed on the portrait (ADR 0055), and the Shield's
/// golden ward when it is shielded; at the right its name, kind, categories and place, its ability,
/// what its keywords mean, what is on it now, and its flavour. Placed by `match.css`. A premium card
/// plays its inspect stream, with its sound, under the portrait's frame once the stream plays
/// (ADR 0073); until then, and for any other card, the face is the still portrait.
public final class InspectView {

    public static final String SCRIM = "inspect-scrim";
    public static final String PANEL = "inspect-panel";
    public static final String FACE = "inspect-face";
    public static final String TEXT = "inspect-text";
    public static final String CLOSE = "inspect-close";
    public static final String VIDEO = "inspect-video";
    public static final String ABILITY = "inspect-ability";
    /// The card's name.
    public static final String NAME = "inspect-card-name";

    /// Where the power and armor badges are on a face, in fractions of it: 171 card-space pixels in
    /// from the top corners (`CardLabels`' badge, 0.12 card units).
    static final double BADGE_X = 171.0 / FrameKeys.CARD_WIDTH;
    static final double BADGE_Y = 171.0 / FrameKeys.CARD_HEIGHT;

    private InspectView() {
    }

    /// The view of `details`, its face once `portrait` has arrived.
    public static Widget of(CardDetails details, Optional<Image> portrait, Texts texts, LabelInks inks, Runnable close) {
        return of(details, portrait, Optional.empty(), texts, inks, close);
    }

    /// The view of `details`, its face once `portrait` has arrived, or `moving` while it plays.
    public static Widget of(CardDetails details, Optional<Image> portrait, Optional<VideoReveal.Moving> moving,
                            Texts texts, LabelInks inks, Runnable close) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(details.name(), Attributes.NONE.id(NAME).classes("inspect-name")));
        lines.add(new Text(details.kind(), Attributes.NONE.classes("inspect-kind")));
        if (!details.categories().isEmpty()) {
            lines.add(new Text(details.categories(), Attributes.NONE.classes("inspect-categories")));
        }
        lines.add(new Text(details.where(), Attributes.NONE.classes("inspect-where")));
        if (!details.ability().isEmpty()) {
            lines.add(ability(details));
        }
        if (!details.keywords().isEmpty()) {
            lines.add(new Text(texts.get(MatchMsg.INSPECT_KEYWORDS), Attributes.NONE.classes(Css.INSPECT_HEADING)));
            details.keywords().forEach(keyword -> lines.add(explained(keyword)));
        }
        // a card that is nowhere (the deck builder's, ADR 0193) has nothing on it to tell
        if (!details.where().isEmpty() || !details.effects().isEmpty()) {
            lines.add(new Text(texts.get(MatchMsg.INSPECT_EFFECTS), Attributes.NONE.classes(Css.INSPECT_HEADING)));
            if (details.effects().isEmpty()) {
                lines.add(new Text(texts.get(MatchMsg.INSPECT_NO_EFFECTS), Attributes.NONE.classes(Css.INSPECT_LINE)));
            }
            details.effects().forEach(effect -> lines.add(explained(effect)));
        }
        if (!details.flavor().isEmpty()) {
            lines.add(new Text(details.flavor(), Attributes.NONE.classes("inspect-flavor")));
        }
        var face = moving.<Widget>map(found -> new Stack(List.of(
                        new VideoView(found.player(), Fit.FILL, Attributes.NONE.id(VIDEO)),
                        new Canvas(new Portrait(Optional.of(found.overlay()), details.stats(), inks), null,
                                Attributes.NONE.classes("inspect-overlay"))),
                        Attributes.NONE.id(FACE)))
                .orElseGet(() -> new Canvas(new Portrait(portrait, details.stats(), inks), null, Attributes.NONE.id(FACE)));
        // The text scrolls when a card says more than the window's height holds (ADR 0156).
        var text = new Scroll(List.of(new Column(lines, Attributes.NONE.id(TEXT))), ScrollAxis.VERTICAL,
                Attributes.NONE.classes("inspect-scroll"));
        var panel = new Row(List.of(face, text, CloseCross.of(CLOSE, close)), Attributes.NONE.id(PANEL));
        return new HudPanel(List.of(panel), Attributes.NONE.id(SCRIM));
    }

    /// The numbers the portrait of a card with `stats` shows: its power, tinted when it is not the
    /// printed one, and its armor.
    public static PortraitMarks marks(CardDetails.Stats stats, LabelInks inks) {
        var tint = stats.powerDelta() == 0 ? OptionalInt.empty() : OptionalInt.of(inks.power(stats.powerDelta()));
        return new PortraitMarks(stats.unit() ? Math.max(0, stats.power()) : PortraitMarks.NONE, tint,
                Math.max(0, stats.armor()));
    }

    /// The ability text in its parts (ADR 0079, ADR 0108): a paragraph per line of the dump's markup,
    /// one wrapped text of runs, every keyword a gold run wherever it stands in the sentence (Goldberry's
    /// `rich-text`, GB-021 fixed), a pause as a gap.
    static Widget ability(CardDetails details) {
        return ability(details, ABILITY);
    }

    /// The ability text in its parts, the column known as `id`.
    public static Widget ability(CardDetails details, String id) {
        var parts = new ArrayList<Widget>();
        for (var part : details.abilityParts()) {
            parts.add(switch (part) {
                case AbilityMarkup.Paragraph(var spans) -> new RichText(spans.stream().map(InspectView::run).toList(),
                        Attributes.NONE.classes("inspect-ability-text"));
                case AbilityMarkup.Pause _ -> new Column(List.of(), Attributes.NONE.classes("inspect-pause"));
            });
        }
        return new Column(parts, Attributes.NONE.id(id).classes("inspect-ability"));
    }

    /// A keyword span as a run classed `inspect-keyword` and by its key (`deploy`, `order`); plain
    /// words as a run in the paragraph's style.
    private static Run run(AbilityMarkup.Span span) {
        return span.keyword().map(key -> new Run(span.text(), Set.of("inspect-keyword", key)))
                .orElseGet(() -> new Run(span.text()));
    }

    /// `Title` in gold beside its text; either alone when the other is empty.
    public static Widget explained(CardDetails.Explained explained) {
        if (explained.title().isEmpty() || explained.text().isEmpty()) {
            var text = explained.title().isEmpty() ? explained.text() : explained.title();
            return new Text(text,
                    Attributes.NONE.classes(explained.text().isEmpty() ? "inspect-effect" : Css.INSPECT_LINE));
        }
        return new Row(List.of(
                new Text(explained.title(), Attributes.NONE.classes("inspect-term")),
                new Text(explained.text(), Attributes.NONE.classes(Css.INSPECT_LINE))),
                Attributes.NONE.classes("inspect-explained"));
    }

    /// The face, fitted into the canvas, and the Shield's ward around it. The numbers that change in
    /// play are on the composed face; one it has no digits for (above 20), or every one while there
    /// is no face, goes on a badge.
    public record Portrait(Optional<Image> image, CardDetails.Stats stats, LabelInks inks) implements StyledPainter {

        /// How many strokes make the ward's glow, and how far it reaches into the face, in fractions
        /// of the face's width.
        static final int WARD_STEPS = 6;
        static final double WARD_REACH = 0.06;

        public Portrait {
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
            if (image.isPresent()) {
                frame.drawImage(image.get(), x, y, w, h);
            } else {
                frame.fillPath(Path.roundRect(x, y, w, h, w * 0.045), 0xFF2A231D);
            }
            if (stats.shielded()) {
                ward(frame, x, y, w, h);
            }
            boolean powerBadge = stats.unit() && !powerOnFace(stats.power());
            boolean armorBadge = stats.armor() > 0 && !onFace(stats.armor());
            if (!powerBadge && !armorBadge) {
                return;
            }
            try (var font = Font.on(style.font().face(), w * 0.1)) {
                if (powerBadge) {
                    badge(frame, font, x + BADGE_X * w, y + BADGE_Y * h, Integer.toString(stats.power()),
                            inks.power(stats.powerDelta()));
                }
                if (armorBadge) {
                    badge(frame, font, x + (1 - BADGE_X) * w, y + BADGE_Y * h, Integer.toString(stats.armor()),
                            inks.armor());
                }
            }
        }

        /// Whether the composed face shows `number` in the card database's digits.
        boolean onFace(int number) {
            return image.isPresent() && number <= NumberSheet.LARGEST;
        }

        /// Whether the composed face shows the power `number`: the card database's digits to 20, the number
        /// font's above (ADR 0120).
        boolean powerOnFace(int number) {
            return image.isPresent() && number <= Marking.WRITTEN;
        }

        /// The Shield's ward, as the card shader draws it on the board (ADR 0053): a golden glow along
        /// the face's edge, strongest at the edge, and a faint warm wash over the face.
        private void ward(Frame frame, double x, double y, double w, double h) {
            int rgb = inks.shield() & 0xFFFFFF;
            frame.fillPath(Path.roundRect(x, y, w, h, w * 0.045), 0x18000000 | rgb);
            double step = w * WARD_REACH / WARD_STEPS;
            for (int i = 0; i < WARD_STEPS; i++) {
                double inset = (i + 0.5) * step;
                int alpha = (int) Math.round(0xC0 * (1 - i / (double) WARD_STEPS));
                frame.strokePath(Path.roundRect(x + inset, y + inset, w - 2 * inset, h - 2 * inset,
                        Math.max(0, w * 0.045 - inset)), Stroke.of(step), alpha << 24 | rgb);
            }
        }

        private void badge(Frame frame, Font font, double cx, double cy, String text, int ink) {
            double radius = font.size() * 0.72;
            frame.fillPath(Path.circle(cx, cy, radius), inks.disc());
            font.draw(frame, cx - font.widthOf(text) / 2, cy + (font.ascent() - font.descent()) / 2, text, ink);
        }
    }
}
