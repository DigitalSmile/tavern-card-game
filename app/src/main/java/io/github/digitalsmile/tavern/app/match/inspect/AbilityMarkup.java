package io.github.digitalsmile.tavern.app.match.inspect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/// A card's ability markup in the parts the inspect view styles (ADR 0079, ADR 0108): the dump's
/// `ability_html` marks every keyword as `<span class="keyword order">Order</span>`, wherever it
/// stands, and the game shows each as a gold run inside its sentence. One paragraph per line of the
/// text, its keyword spans and plain stretches in order, and an empty line kept as a pause. Works on
/// the markup of any language; a text without markup is paragraphs of plain spans.
public final class AbilityMarkup {

    /// A keyword span: its key (`deploy`, `order`, or none when the markup has `class="keyword"` alone)
    /// and its words.
    private static final Pattern KEYWORD = Pattern.compile("<span class=\"keyword(?: ([\\w-]+))?\">(.*?)</span>");
    /// Any other tag, dropped.
    private static final Pattern TAG = Pattern.compile("<[^>]+>");

    private AbilityMarkup() {
    }

    /// One part of the text.
    public sealed interface Part {
    }

    /// A line of the text: its spans in reading order, never empty.
    public record Paragraph(List<Span> spans) implements Part {
        public Paragraph {
            spans = List.copyOf(spans);
            if (spans.isEmpty()) {
                throw new IllegalArgumentException("an empty paragraph");
            }
        }
    }

    /// A stretch of a paragraph: a keyword (with its key, lower-cased) or plain words.
    public record Span(String text, Optional<String> keyword) {
        public Span {
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(keyword, "keyword");
        }

        public static Span plain(String text) {
            return new Span(text, Optional.empty());
        }

        public static Span keyword(String text, String key) {
            return new Span(text, Optional.of(key.toLowerCase(Locale.ROOT)));
        }

        /// Whether it is a keyword.
        public boolean isKeyword() {
            return keyword.isPresent();
        }
    }

    /// An empty line between paragraphs.
    public record Pause() implements Part {
    }

    /// `html`'s parts, in order; no pause at either end, never two together.
    public static List<Part> parse(String html) {
        var parts = new ArrayList<Part>();
        for (var raw : html.split("\n", -1)) {
            var spans = spans(raw);
            if (spans.isEmpty()) {
                pause(parts);
            } else {
                parts.add(new Paragraph(spans));
            }
        }
        return finish(parts);
    }

    /// `text`'s parts without markup: a plain span per line.
    public static List<Part> plain(String text) {
        var parts = new ArrayList<Part>();
        for (var raw : text.split("\n", -1)) {
            var line = raw.strip();
            if (line.isEmpty()) {
                pause(parts);
            } else {
                parts.add(new Paragraph(List.of(Span.plain(line))));
            }
        }
        return finish(parts);
    }

    /// The spans of one line: keyword spans as keywords, the rest as plain text with other tags
    /// dropped, the line's ends stripped, and empty stretches left out.
    private static List<Span> spans(String line) {
        var spans = new ArrayList<Span>();
        var matcher = KEYWORD.matcher(line);
        int at = 0;
        while (matcher.find()) {
            plain(spans, line.substring(at, matcher.start()), spans.isEmpty());
            var words = TAG.matcher(matcher.group(2)).replaceAll("");
            if (!words.isBlank()) {
                if (matcher.group(1) == null) {
                    plain(spans, words, spans.isEmpty());
                } else {
                    spans.add(Span.keyword(words, matcher.group(1)));
                }
            }
            at = matcher.end();
        }
        plain(spans, line.substring(at), spans.isEmpty());
        if (!spans.isEmpty()) {
            var last = spans.getLast();
            var trimmed = last.text().stripTrailing();
            if (trimmed.isEmpty()) {
                spans.removeLast();
            } else if (!trimmed.equals(last.text())) {
                spans.set(spans.size() - 1, new Span(trimmed, last.keyword()));
            }
        }
        return spans;
    }

    /// Adds `raw` without its tags as plain words, joined onto a plain span before it.
    private static void plain(List<Span> spans, String raw, boolean first) {
        var text = TAG.matcher(raw).replaceAll("");
        if (first) {
            text = text.stripLeading();
        }
        if (text.isEmpty()) {
            return;
        }
        if (!spans.isEmpty() && !spans.getLast().isKeyword()) {
            spans.set(spans.size() - 1, Span.plain(spans.getLast().text() + text));
        } else {
            spans.add(Span.plain(text));
        }
    }

    private static void pause(List<Part> parts) {
        if (!parts.isEmpty() && !(parts.getLast() instanceof Pause)) {
            parts.add(new Pause());
        }
    }

    private static List<Part> finish(List<Part> parts) {
        if (!parts.isEmpty() && parts.getLast() instanceof Pause) {
            parts.removeLast();
        }
        return List.copyOf(parts);
    }
}
