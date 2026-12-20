package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.paint.Path;
import dev.goldberry.paint.StyledPainter;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.Font;

import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup;

import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;

/// The hovered card's name in a plate just above it (ADR 0053) and its ability in a box just below
/// it ([AbilityBox], ADR 0124), as [CardLabels] places them, on a canvas of their own so that they
/// are drawn in the game's text face while the numbers keep Inter (ADR 0132). The ability's keywords
/// are gold and its numbers white over the cream of its words (ADR 0155). With the owner's UI kit the
/// name sits on the kit's name plate and the ability in its plain small panel (ADR 0164), else on
/// rounded plates drawn from colours.
///
/// @param labels where the tags go, and in which colours
/// @param markup a card id's ability markup (the dump's `ability_html`), blank without any
/// @param plates the kit's plates, or none
public record CardTags(CardLabels labels, IntFunction<String> markup, BoardPlates plates) implements StyledPainter {

    /// The ability's inks by accent: its words, its keywords, its numbers.
    static final int WORDS = 0xFFE8DCC0;
    static final int KEYWORDS = 0xFFF7D761;
    static final int NUMBERS = 0xFFFFFFFF;

    public CardTags {
        Objects.requireNonNull(labels, "labels");
        Objects.requireNonNull(markup, "markup");
        Objects.requireNonNull(plates, "plates");
    }

    /// Tags on plates drawn from colours.
    public CardTags(CardLabels labels, IntFunction<String> markup) {
        this(labels, markup, BoardPlates.NONE);
    }

    /// Tags whose ability has no markup: no keyword is accented.
    public CardTags(CardLabels labels) {
        this(labels, _ -> "");
    }

    /// The padding at a name plate's ends, `height` high, for a name in `font` size: room for the kit
    /// plate's pointed ends when it has one.
    double namePad(double fontSize, double height) {
        double pad = fontSize * 0.6;
        return plates.name().map(plate -> Math.max(pad,
                plate.sides(BoardPlates.fitted(plate, height)).left() + fontSize * 0.25)).orElse(pad);
    }

    /// The ability of `tag` in parts: its markup's when the card has one, else its plain text's.
    List<AbilityMarkup.Part> parts(CardLabels.AbilityTag tag) {
        var html = tag.cardId() == CardLabels.AbilityTag.NO_CARD ? "" : markup.apply(tag.cardId());
        return html == null || html.isBlank() ? AbilityMarkup.plain(tag.text()) : AbilityMarkup.parse(html);
    }

    /// The ink of `accent`.
    static int ink(AbilityBox.Accent accent) {
        return switch (accent) {
            case PLAIN -> WORDS;
            case KEYWORD -> KEYWORDS;
            case NUMBER -> NUMBERS;
        };
    }

    @Override
    public void paint(Frame frame, LogicalSize size, CanvasStyle style) {
        if (size.width() <= 0 || size.height() <= 0) {
            return;
        }
        double aspect = size.width() / (double) size.height();
        var inks = labels.inks();
        labels.nameTag(aspect).ifPresent(tag -> {
            try (var font = Font.on(style.font().face(), Math.max(15, size.height() * 0.022))) {
                double width = font.widthOf(tag.name());
                double height = font.size() * 1.5;
                double pad = namePad(font.size(), height);
                double x = Math.clamp(tag.fx() * size.width() - width / 2 - pad, 4, size.width() - width - 2 * pad - 4);
                double y = Math.max(4, tag.fy() * size.height() - height - font.size() * 0.3);
                boolean kit = plates.name().map(found -> found.draw(frame, x, y, width + 2 * pad, height,
                        BoardPlates.fitted(found, height), 1)).orElse(false);
                if (!kit) {
                    frame.fillPath(Path.roundRect(x, y, width + 2 * pad, height, height / 3), inks.disc());
                }
                font.draw(frame, x + pad, y + (height + font.ascent() - font.descent()) / 2, tag.name(), inks.power(0));
            }
        });
        labels.abilityTag(aspect).ifPresent(tag -> {
            // The ability box wraps at one size, so it can measure and draw with the same font.
            try (var font = Font.on(style.font().face(), CardLabels.abilitySize(size.height()))) {
                var box = CardLabels.abilityBox(tag, parts(tag), size.width(), size.height(),
                        (text, _) -> font.widthOf(text));
                boolean kit = plates.ability().map(found -> found.draw(frame, box.left(), box.top(), box.width(),
                        box.height(), BoardPlates.framing(found, box.pad()), 1)).orElse(false);
                if (!kit) {
                    frame.fillPath(Path.roundRect(box.left(), box.top(), box.width(), box.height(), box.pad()),
                            inks.disc());
                }
                double baseline = box.top() + box.pad() + font.ascent();
                for (var line : box.lines()) {
                    double x = box.left() + box.pad();
                    for (var run : line.runs()) {
                        font.draw(frame, x, baseline, run.text(), ink(run.accent()));
                        x += font.widthOf(run.text());
                    }
                    baseline += box.size() * AbilityBox.LEADING;
                }
            }
        });
    }
}
