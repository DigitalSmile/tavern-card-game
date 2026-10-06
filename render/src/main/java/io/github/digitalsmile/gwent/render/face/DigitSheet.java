package io.github.digitalsmile.gwent.render.face;

import java.util.List;
import java.util.Objects;

/// The digits the board's signs write their counts in (ADR 0056): 0 to 9 in gwent's number font on
/// one layer of the face array, asked for with [FaceProvider#take] like a face.
///
/// @param key    the layer's face key
/// @param glyphs per digit, the box its glyph fills on the layer: from its pen position to its advance
///               across, the font's ascent to its descent down
public record DigitSheet(long key, List<Glyph> glyphs) {

    /// One digit: where it lies on the layer, and its width over its height on the layer's pixels.
    public record Glyph(NumberSheet.Box box, float aspect) {

        public Glyph {
            Objects.requireNonNull(box, "box");
            if (!(aspect > 0)) {
                throw new IllegalArgumentException("aspect " + aspect);
            }
        }
    }

    public DigitSheet {
        glyphs = List.copyOf(glyphs);
        if (glyphs.size() != 10) {
            throw new IllegalArgumentException(glyphs.size() + " glyphs, not 10");
        }
    }

    /// The glyph of `digit`, 0 to 9.
    public Glyph glyph(int digit) {
        return glyphs.get(digit);
    }

    /// How wide `number` (0 or more) is written, over the height of its digits.
    public float width(int number) {
        if (number < 0) {
            throw new IllegalArgumentException("no digits for " + number);
        }
        float width = 0;
        for (char c : Integer.toString(number).toCharArray()) {
            width += glyph(c - '0').aspect();
        }
        return width;
    }
}
