package io.github.digitalsmile.gwent.render.sign;

import io.github.digitalsmile.gwent.render.math.Mat4;

import java.nio.ByteBuffer;
import java.util.Objects;

/// One sign drawn: a shape at a pose with its three paints (ADR 0056), [SignMesh]'s slots A, B and C.
///
/// @param model the shape's space to world space: a rotation, a uniform scale and a place
public record SignProp(SignShape shape, Mat4 model, Paint a, Paint b, Paint c) {

    /// Bytes per instance: three rows of the model matrix and three paints.
    public static final int STRIDE = 96;

    public SignProp {
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(c, "c");
    }

    /// Writes this instance's [#STRIDE] bytes at `out`'s position.
    public void put(ByteBuffer out) {
        model.putRows(out, 3);
        for (var paint : new Paint[]{a, b, c}) {
            out.putFloat(paint.colour().x()).putFloat(paint.colour().y()).putFloat(paint.colour().z()).putFloat(paint.glow());
        }
    }
}
