package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.face.NumberSheet;
import io.github.digitalsmile.tavern.render.math.Mat4;

import java.nio.ByteBuffer;
import java.util.Objects;

/// One digit of a count drawn on a sign (ADR 0056): the unit quad (x and y from 0 to 1, facing +z)
/// placed by `model`, showing `glyph` of the digit sheet's layer in `paint`.
public record DigitQuad(Mat4 model, NumberSheet.Box glyph, Paint paint) {

    /// Bytes per instance: three rows of the model matrix, the glyph's box and the paint.
    public static final int STRIDE = 80;

    public DigitQuad {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(glyph, "glyph");
        Objects.requireNonNull(paint, "paint");
    }

    /// Writes this instance's [#STRIDE] bytes at `out`'s position.
    public void put(ByteBuffer out) {
        model.putRows(out, 3);
        out.putFloat(glyph.u0()).putFloat(glyph.v0()).putFloat(glyph.u1()).putFloat(glyph.v1());
        var colour = paint.colour();
        out.putFloat(colour.x()).putFloat(colour.y()).putFloat(colour.z()).putFloat(paint.glow());
    }
}
