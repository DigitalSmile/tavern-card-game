package io.github.digitalsmile.gwent.render.card;

import io.github.digitalsmile.gwent.render.math.Mat4;
import io.github.digitalsmile.gwent.render.vfx.CardSurface;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Objects;
import java.util.function.LongToIntFunction;

/// One drawn card: where the mesh goes and how its face looks. Many of them are one instanced draw.
///
/// Packed as [#STRIDE] bytes per instance, the vertex shader's inputs 3 to 10: the model matrix's
/// first three rows (the fourth is always `0 0 0 1`), the tint with the gold flag in w,
/// `(hover, selected, mark, seed)`, the face texture array's layers of the front and the back
/// (`-1` for none; ADR 0049) with the card's marks (power and tone, armor and shield; ADR 0053), and
/// what the effects playing do to its surface (ADR 0063).
///
/// @param model    card space to world space: rigid or uniformly scaled, so it also turns the normals
/// @param hover    0..1, the hover glow
/// @param selected 0..1, the selection glow
/// @param mark     0..1, the rim of a card the player can act on (a legal target, a playable card)
/// @param surface  the effects' flash, glow, dissolve and sweep on it (its jolt is in `model`)
public record CardInstance(Mat4 model, CardLook look, float hover, float selected, float mark, CardSurface surface) {

    public static final int STRIDE = 128;

    public CardInstance {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(look, "look");
        Objects.requireNonNull(surface, "surface");
    }

    /// A card no effect plays on.
    public CardInstance(Mat4 model, CardLook look, float hover, float selected, float mark) {
        this(model, look, hover, selected, mark, CardSurface.NONE);
    }

    /// An unmarked card.
    public CardInstance(Mat4 model, CardLook look, float hover, float selected) {
        this(model, look, hover, selected, 0);
    }

    /// Writes this instance's [#STRIDE] bytes at `out`'s position, its face keys turned into layers
    /// by `layers`.
    public void put(ByteBuffer out, LongToIntFunction layers) {
        model.putRows(out, 3);
        out.putFloat(look.red()).putFloat(look.green()).putFloat(look.blue()).putFloat(look.gold() ? 1 : 0);
        out.putFloat(hover).putFloat(selected).putFloat(mark).putFloat(look.seed() & 0xFFFF);
        out.putFloat(layer(look.face(), layers)).putFloat(layer(look.back(), layers))
                .putFloat(look.marks().packedPower()).putFloat(look.marks().packedArmor());
        surface.put(out);
    }

    /// `instances` packed in order, in native byte order, flipped for reading; no composed faces.
    public static ByteBuffer pack(List<CardInstance> instances) {
        return pack(instances, _ -> -1);
    }

    /// `instances` packed in order, in native byte order, flipped for reading; face keys turned into
    /// layers of the face texture array by `layers` (`-1` for none).
    public static ByteBuffer pack(List<CardInstance> instances, LongToIntFunction layers) {
        var out = ByteBuffer.allocate(Math.max(1, instances.size()) * STRIDE).order(ByteOrder.nativeOrder());
        instances.forEach(instance -> instance.put(out, layers));
        return out.flip();
    }

    private static float layer(long key, LongToIntFunction layers) {
        return key == CardLook.NO_FACE ? -1 : layers.applyAsInt(key);
    }
}
