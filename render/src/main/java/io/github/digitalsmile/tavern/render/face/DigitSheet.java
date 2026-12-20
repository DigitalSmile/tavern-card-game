package io.github.digitalsmile.tavern.render.face;

import java.util.List;
import java.util.Objects;

/// The digits the board's signs write their counts in (ADR 0056): 0 to 9 in tavern's number font on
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

    /// Floats [#uniforms] writes: the card shader's `digitSheet`, `glyphs[10]` and `glyphAspects[3]`.
    public static final int UNIFORMS = 4 + 4 * 10 + 4 * 3;

    /// The card shader's uniforms for writing a power above the number sheet's cells from this sheet
    /// (ADR 0120): its `layer` in the face array (-1 while it is not resident), how high a line of
    /// digits is over the power box's height, each glyph's box and each glyph's aspect.
    public float[] uniforms(int layer, float lineHeight) {
        var out = new float[UNIFORMS];
        out[0] = layer;
        out[1] = lineHeight;
        for (int digit = 0; digit < 10; digit++) {
            var box = glyph(digit).box();
            int at = 4 + 4 * digit;
            out[at] = box.u0();
            out[at + 1] = box.v0();
            out[at + 2] = box.u1();
            out[at + 3] = box.v1();
            out[4 + 40 + digit] = glyph(digit).aspect();
        }
        return out;
    }

    /// The uniforms without a sheet: layer -1, so no power above the cells is written.
    public static float[] noUniforms() {
        var out = new float[UNIFORMS];
        out[0] = -1;
        return out;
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
