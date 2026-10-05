package io.github.digitalsmile.gwent.render.card;

import io.github.digitalsmile.gwent.render.math.Mat4;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Objects;

/// One drawn card: where the mesh goes and how its face looks. Many of them are one instanced draw.
///
/// Packed as [#STRIDE] bytes per instance, the vertex shader's inputs 3 to 7: the model matrix's
/// first three rows (the fourth is always `0 0 0 1`), the tint with the gold flag in w, and
/// `(hover, selected, 0, seed)`.
///
/// @param model    card space to world space: rigid or uniformly scaled, so it also turns the normals
/// @param hover    0..1, the hover glow
/// @param selected 0..1, the selection glow
public record CardInstance(Mat4 model, CardLook look, float hover, float selected) {

    public static final int STRIDE = 80;

    public CardInstance {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(look, "look");
    }

    /// Writes this instance's [#STRIDE] bytes at `out`'s position.
    public void put(ByteBuffer out) {
        model.putRows(out, 3);
        out.putFloat(look.red()).putFloat(look.green()).putFloat(look.blue()).putFloat(look.gold() ? 1 : 0);
        out.putFloat(hover).putFloat(selected).putFloat(0).putFloat(look.seed() & 0xFFFF);
    }

    /// `instances` packed in order, in native byte order, flipped for reading.
    public static ByteBuffer pack(List<CardInstance> instances) {
        var out = ByteBuffer.allocate(Math.max(1, instances.size()) * STRIDE).order(ByteOrder.nativeOrder());
        instances.forEach(instance -> instance.put(out));
        return out.flip();
    }
}
