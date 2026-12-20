package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// The hovered card's ability in a box by the card (ADR 0124; over its face's lower part in ADR
/// 0123), in view pixels: the text set at one size and wrapped at word boundaries to the box's width,
/// the box just as high as the text needs. [CardLabels] picks the size and where the box stands
/// (ADR 0152): the size never shrinks to fit the room, the box moves instead. Its words carry their
/// accents (ADR 0155): the keywords as the dump's markup marks them, and the numbers.
///
/// @param left   the box's left edge
/// @param top    its top edge
/// @param width  its width
/// @param height its height
/// @param size   the font size the lines are set in
/// @param lines  the wrapped lines, top first
public record AbilityBox(double left, double top, double width, double height, double size, List<Line> lines) {

    /// The padding round the text, over the font size.
    static final double PAD = 0.7;
    /// A line's height over the font size.
    static final double LEADING = 1.25;

    /// How wide `text` is set at font size `size`, in pixels.
    @FunctionalInterface
    public interface Measure {
        double width(String text, double size);
    }

    /// How a stretch of the text stands out (ADR 0155).
    public enum Accent {
        /// The sentence's own words.
        PLAIN,
        /// A keyword, gold as in the inspect view.
        KEYWORD,
        /// A number: by how much, for how long.
        NUMBER
    }

    /// A stretch of a line in one accent.
    public record Run(String text, Accent accent) {

        public Run {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(accent, "accent");
        }
    }

    /// One wrapped line: its runs in reading order.
    public record Line(List<Run> runs) {

        public Line {
            runs = List.copyOf(runs);
        }

        /// The line's words, without their accents.
        public String text() {
            var out = new StringBuilder();
            runs.forEach(run -> out.append(run.text()));
            return out.toString();
        }
    }

    public AbilityBox {
        lines = List.copyOf(lines);
    }

    /// `text`, without markup, set at `size` in a box `width` wide whose top left corner is at
    /// `left`, `top`.
    public static AbilityBox set(String text, double left, double top, double width, double size, Measure measure) {
        Objects.requireNonNull(text, "text");
        return set(AbilityMarkup.plain(text), left, top, width, size, measure);
    }

    /// The ability's `parts` (its markup's paragraphs) set at `size` in a box `width` wide whose top
    /// left corner is at `left`, `top`.
    public static AbilityBox set(List<AbilityMarkup.Part> parts, double left, double top, double width, double size,
                                 Measure measure) {
        Objects.requireNonNull(parts, "parts");
        Objects.requireNonNull(measure, "measure");
        double pad = size * PAD;
        var lines = wrap(parts, width - 2 * pad, size, measure);
        return new AbilityBox(left, top, width, lines.size() * size * LEADING + 2 * pad, size, lines);
    }

    /// This box with its top left corner at `left`, `top`.
    public AbilityBox at(double left, double top) {
        return new AbilityBox(left, top, width, height, size, lines);
    }

    /// This box moved up just as far as keeps its bottom above `limit`.
    public AbilityBox above(double limit) {
        return top + height <= limit ? this : at(left, limit - height);
    }

    /// The padding round the text.
    public double pad() {
        return size * PAD;
    }

    /// `text`'s words in lines no wider than `width` at `size`; a word wider than that stands alone.
    /// A line break in the text starts a new line.
    static List<String> wrap(String text, double width, double size, Measure measure) {
        return wrap(AbilityMarkup.plain(text), width, size, measure).stream().map(Line::text).toList();
    }

    /// The paragraphs of `parts` in lines no wider than `width` at `size`, every word in its accents;
    /// a paragraph starts a new line, and a pause between them takes none.
    static List<Line> wrap(List<AbilityMarkup.Part> parts, double width, double size, Measure measure) {
        var out = new ArrayList<Line>();
        for (var part : parts) {
            if (!(part instanceof AbilityMarkup.Paragraph(var spans))) {
                continue;
            }
            var line = new ArrayList<Run>();
            var text = new StringBuilder();
            for (var word : words(spans)) {
                var wordText = new Line(word).text();
                var longer = text.isEmpty() ? wordText : text + " " + wordText;
                if (!text.isEmpty() && measure.width(longer, size) > width) {
                    out.add(new Line(merged(line)));
                    line = new ArrayList<>();
                    text = new StringBuilder();
                }
                if (!text.isEmpty()) {
                    line.add(new Run(" ", Accent.PLAIN));
                    text.append(' ');
                }
                line.addAll(word);
                text.append(wordText);
            }
            if (!line.isEmpty()) {
                out.add(new Line(merged(line)));
            }
        }
        return out;
    }

    /// A paragraph's words, split at white space, each its runs: a keyword span's letters are
    /// keywords, a digit outside one a number, the rest plain. A keyword and the colon after it
    /// (`Deploy:`) are one word.
    private static List<List<Run>> words(List<AbilityMarkup.Span> spans) {
        var chars = new StringBuilder();
        var accents = new ArrayList<Accent>();
        for (var span : spans) {
            for (int i = 0; i < span.text().length(); i++) {
                char c = span.text().charAt(i);
                chars.append(c);
                accents.add(span.isKeyword() ? Accent.KEYWORD : Character.isDigit(c) ? Accent.NUMBER : Accent.PLAIN);
            }
        }
        var words = new ArrayList<List<Run>>();
        var word = new ArrayList<Run>();
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!word.isEmpty()) {
                    words.add(merged(word));
                    word = new ArrayList<>();
                }
                continue;
            }
            word.add(new Run(String.valueOf(c), accents.get(i)));
        }
        if (!word.isEmpty()) {
            words.add(merged(word));
        }
        return words;
    }

    /// `runs` with neighbours of one accent joined.
    private static List<Run> merged(List<Run> runs) {
        var out = new ArrayList<Run>();
        for (var run : runs) {
            if (!out.isEmpty() && out.getLast().accent() == run.accent()) {
                out.set(out.size() - 1, new Run(out.getLast().text() + run.text(), run.accent()));
            } else {
                out.add(run);
            }
        }
        return out;
    }
}
