package io.github.digitalsmile.gwent.app.match.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// The hovered card's ability in a box just below the card (ADR 0124; over its face's lower part in
/// ADR 0123), in view pixels: the text wrapped at word boundaries to the box's width, as large as
/// lets it fit the room, and the box grown down from the room's top just as far as the text needs.
///
/// @param left   the box's left edge
/// @param top    its top edge
/// @param width  its width
/// @param height its height
/// @param size   the font size the lines are set in
/// @param lines  the wrapped lines, top first
public record AbilityBox(double left, double top, double width, double height, double size, List<String> lines) {

    /// The padding round the text, over the box's width.
    static final double PAD = 0.06;
    /// A line's height over the font size.
    static final double LEADING = 1.25;
    /// The largest font size over the box's width, and the smallest size it shrinks to.
    static final double LARGEST = 1 / 16.0;
    static final double SMALLEST = 12;
    /// How much a size shrinks each try.
    static final double STEP = 0.92;

    /// How wide `text` is set at font size `size`, in pixels.
    @FunctionalInterface
    public interface Measure {
        double width(String text, double size);
    }

    public AbilityBox {
        lines = List.copyOf(lines);
    }

    /// `text` fitted to the room `width` wide whose top edge is `top` and which is `room` high, from
    /// `left`: the largest size whose lines fit, down to [#SMALLEST], below which the box grows past
    /// the room.
    public static AbilityBox fit(String text, double left, double top, double width, double room, Measure measure) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(measure, "measure");
        double pad = width * PAD;
        double size = Math.max(SMALLEST, width * LARGEST);
        var lines = wrap(text, width - 2 * pad, size, measure);
        while (size > SMALLEST && height(lines.size(), size, pad) > room) {
            size = Math.max(SMALLEST, size * STEP);
            lines = wrap(text, width - 2 * pad, size, measure);
        }
        double height = height(lines.size(), size, pad);
        return new AbilityBox(left, top, width, height, size, lines);
    }

    /// This box moved up just as far as keeps its bottom above `limit`.
    public AbilityBox above(double limit) {
        return top + height <= limit ? this : new AbilityBox(left, limit - height, width, height, size, lines);
    }

    /// The padding round the text.
    public double pad() {
        return width * PAD;
    }

    private static double height(int lines, double size, double pad) {
        return lines * size * LEADING + 2 * pad;
    }

    /// `text`'s words in lines no wider than `width` at `size`; a word wider than that stands alone.
    /// A line break in the text starts a new line.
    static List<String> wrap(String text, double width, double size, Measure measure) {
        var out = new ArrayList<String>();
        for (var paragraph : text.strip().split("\\R")) {
            var line = new StringBuilder();
            for (var word : paragraph.strip().split("\\s+")) {
                if (word.isEmpty()) {
                    continue;
                }
                var longer = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && measure.width(longer, size) > width) {
                    out.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(longer);
                }
            }
            if (!line.isEmpty()) {
                out.add(line.toString());
            }
        }
        return out;
    }
}
