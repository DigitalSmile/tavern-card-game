package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.board.art.TablePicture;
import io.github.digitalsmile.tavern.render.math.Mat4;

import java.nio.ByteBuffer;
import java.util.Objects;

/// One sign drawn: a shape at a pose with its three paints (ADR 0056), [SignMesh]'s slots A, B and C,
/// and the pictures its top and bottom wear (ADR 0119): layers of the signs' array, or
/// [TablePicture#NONE] for the paint alone.
///
/// @param model  the shape's space to world space: a rotation, a uniform scale and a place
/// @param top    the layer the top wears
/// @param bottom the layer the bottom wears (the coin's other face)
public record SignProp(SignShape shape, Mat4 model, Paint a, Paint b, Paint c, int top, int bottom) {

    /// Bytes per instance: three rows of the model matrix, three paints and the two layers.
    public static final int STRIDE = 112;

    public SignProp {
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(c, "c");
        if (top < TablePicture.NONE || bottom < TablePicture.NONE) {
            throw new IllegalArgumentException("layers " + top + ", " + bottom);
        }
    }

    /// A sign in its paints alone.
    public SignProp(SignShape shape, Mat4 model, Paint a, Paint b, Paint c) {
        this(shape, model, a, b, c, TablePicture.NONE, TablePicture.NONE);
    }

    /// Writes this instance's [#STRIDE] bytes at `out`'s position.
    public void put(ByteBuffer out) {
        model.putRows(out, 3);
        for (var paint : new Paint[]{a, b, c}) {
            out.putFloat(paint.colour().x()).putFloat(paint.colour().y()).putFloat(paint.colour().z()).putFloat(paint.glow());
        }
        out.putFloat(top).putFloat(bottom).putFloat(0).putFloat(0);
    }
}
