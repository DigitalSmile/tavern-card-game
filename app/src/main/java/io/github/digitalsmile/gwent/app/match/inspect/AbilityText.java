package io.github.digitalsmile.gwent.app.match.inspect;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/// A card's ability text in parts the inspect view can style (ADR 0079): one line per paragraph of
/// the dump's text, a paragraph that opens with a keyword ("Order: …", "Charges: 3", "Formation.")
/// split into the keyword and the rest, and an empty line kept as a pause. Works on the plain text of
/// any language: a keyword is the paragraph's first one to three capitalised words before a colon,
/// or the whole paragraph when it is one to three capitalised words and a full stop.
public final class AbilityText {

    /// A capitalised word or three (letters, apostrophes, hyphens), a colon, the rest.
    private static final Pattern LABELLED = Pattern.compile("^(\\p{Lu}[\\p{L}'’-]*(?: [\\p{L}'’-]+){0,2}):\\s*(.*)$");
    /// One to three capitalised words and a full stop, nothing else: a sentence's later words are not
    /// capitalised.
    private static final Pattern ALONE = Pattern.compile("^(\\p{Lu}[\\p{L}'’-]*(?: \\p{Lu}[\\p{L}'’-]*){0,2})\\.$");

    private AbilityText() {
    }

    /// One part of the text.
    public sealed interface Part {
    }

    /// A paragraph opening with `keyword`; `rest` may be empty ("Formation.").
    public record Keyword(String keyword, String rest) implements Part {
        public Keyword {
            Objects.requireNonNull(keyword, "keyword");
            Objects.requireNonNull(rest, "rest");
        }
    }

    /// A paragraph without a keyword.
    public record Plain(String text) implements Part {
        public Plain {
            Objects.requireNonNull(text, "text");
        }
    }

    /// An empty line between paragraphs.
    public record Pause() implements Part {
    }

    /// `text`'s parts, in order; no pause at either end, never two together.
    public static List<Part> parse(String text) {
        var parts = new ArrayList<Part>();
        for (var raw : text.split("\n", -1)) {
            var line = raw.strip();
            if (line.isEmpty()) {
                if (!parts.isEmpty() && !(parts.getLast() instanceof Pause)) {
                    parts.add(new Pause());
                }
                continue;
            }
            var labelled = LABELLED.matcher(line);
            var alone = ALONE.matcher(line);
            if (labelled.matches()) {
                parts.add(new Keyword(labelled.group(1), labelled.group(2)));
            } else if (alone.matches()) {
                parts.add(new Keyword(alone.group(1), ""));
            } else {
                parts.add(new Plain(line));
            }
        }
        if (!parts.isEmpty() && parts.getLast() instanceof Pause) {
            parts.removeLast();
        }
        return List.copyOf(parts);
    }
}
