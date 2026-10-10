package io.github.digitalsmile.gwent.app.match.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// The hovered card's ability in a box by the card (ADR 0124; over its face's lower part in ADR
/// 0123), in view pixels: the text set at one size and wrapped at word boundaries to the box's width,
/// the box just as high as the text needs. [CardLabels] picks the size and where the box stands
/// (ADR 0152): the size never shrinks to fit the room, the box moves instead.
///
/// @param left   the box's left edge
/// @param top    its top edge
/// @param width  its width
/// @param height its height
/// @param size   the font size the lines are set in
/// @param lines  the wrapped lines, top first
public record AbilityBox(double left, double top, double width, double height, double size, List<String> lines) {

    /// The padding round the text, over the font size.
    static final double PAD = 0.7;
    /// A line's height over the font size.
    static final double LEADING = 1.25;

    /// How wide `text` is set at font size `size`, in pixels.
    @FunctionalInterface
    public interface Measure {
        double width(String text, double size);
    }

    public AbilityBox {
        lines = List.copyOf(lines);
    }

    /// `text` set at `size` in a box `width` wide whose top left corner is at `left`, `top`.
    public static AbilityBox set(String text, double left, double top, double width, double size, Measure measure) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(measure, "measure");
        double pad = size * PAD;
        var lines = wrap(text, width - 2 * pad, size, measure);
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
