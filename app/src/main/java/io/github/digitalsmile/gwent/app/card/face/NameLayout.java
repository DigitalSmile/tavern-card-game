package io.github.digitalsmile.gwent.app.card.face;

import java.util.ArrayList;
import java.util.List;

/// Fits a card's name into a box on its face (ADR 0049): one line at the largest size that fits;
/// else two lines, broken between words, at the largest size whose two lines fit; else two lines at
/// the smallest size, the second cut with an ellipsis.
final class NameLayout {

    /// A line's height over the font size.
    static final double LINE_SPACING = 1.12;
    static final String ELLIPSIS = "…";
    private static final double STEP = 0.5;

    private NameLayout() {
    }

    /// How wide `text` is at `size` pixels.
    @FunctionalInterface
    interface Measure {
        double width(double size, String text);
    }

    /// The size and lines chosen.
    record Fit(double size, List<String> lines) {

        Fit {
            lines = List.copyOf(lines);
        }
    }

    static Fit fit(String name, double width, double height, double largest, double smallest, Measure measure) {
        var text = name.strip();
        for (double size = largest; size >= smallest; size -= STEP) {
            if (size * LINE_SPACING <= height && measure.width(size, text) <= width) {
                return new Fit(size, List.of(text));
            }
        }
        for (double size = largest; size >= smallest; size -= STEP) {
            if (2 * size * LINE_SPACING > height) {
                continue;
            }
            var lines = wrap(text, width, size, measure);
            if (lines.size() <= 2 && fits(lines, width, size, measure)) {
                return new Fit(size, lines);
            }
        }
        double size = Math.min(smallest, height / (2 * LINE_SPACING));
        var lines = wrap(text, width, size, measure);
        var kept = new ArrayList<String>(lines.subList(0, Math.min(2, lines.size())));
        if (lines.size() > 2 || measure.width(size, kept.getLast()) > width) {
            var rest = String.join(" ", lines.subList(kept.size() - 1, lines.size()));
            kept.set(kept.size() - 1, cut(rest, width, size, measure));
        }
        if (kept.size() == 2 && measure.width(size, kept.getFirst()) > width) {
            kept.set(0, cut(kept.getFirst(), width, size, measure));
        }
        return new Fit(size, kept);
    }

    private static boolean fits(List<String> lines, double width, double size, Measure measure) {
        return lines.stream().allMatch(line -> measure.width(size, line) <= width);
    }

    /// `text` broken greedily between words into lines no wider than `width`; a word wider than that
    /// is a line of its own.
    static List<String> wrap(String text, double width, double size, Measure measure) {
        var lines = new ArrayList<String>();
        var line = new StringBuilder();
        for (var word : text.split("\\s+")) {
            var candidate = line.isEmpty() ? word : line + " " + word;
            if (line.isEmpty() || measure.width(size, candidate) <= width) {
                line.setLength(0);
                line.append(candidate);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    /// The longest start of `text` that fits `width` with an ellipsis after it.
    static String cut(String text, double width, double size, Measure measure) {
        for (int end = text.length(); end > 0; end--) {
            var candidate = text.substring(0, end).stripTrailing() + ELLIPSIS;
            if (measure.width(size, candidate) <= width) {
                return candidate;
            }
        }
        return ELLIPSIS;
    }
}
