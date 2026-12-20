package io.github.digitalsmile.tavern.render.card;

import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.vfx.CardSurface;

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
/// (`-1` for none; ADR 0049) with the card's marks (power and tone, armor and shield; ADR 0053),
/// what the effects playing do to its surface (ADR 0063), and its moving art (ADR 0072): the layer of
/// the overlay its video plays under, the video's slot and how far it has faded in (`-1, -1, 0` for
/// none), and 1 for a premium card, whose border is foil (ADR 0073).
///
/// @param model    card space to world space: rigid or uniformly scaled, so it also turns the normals
/// @param hover    0..1, the hover glow
/// @param selected 0..1, the selection glow
/// @param mark     0..1, the rim of a card the player can act on (a legal target, a playable card)
/// @param surface  the effects' flash, glow, dissolve and sweep on it (its jolt is in `model`)
public record CardInstance(Mat4 model, CardLook look, float hover, float selected, float mark, CardSurface surface) {

    public static final int STRIDE = 144;

    /// Where the premium cards' videos are shown (ADR 0072).
    public interface Videos {

        /// No video shows.
        Videos NONE = new Videos() {
            @Override
            public int slot(long video) {
                return -1;
            }

            @Override
            public float amount(long video) {
                return 0;
            }
        };

        /// The slot `video` is shown in, -1 for none.
        int slot(long video);

        /// How much of `video` shows over its still, 0..1.
        float amount(long video);
    }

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
    /// by `layers`, without its video.
    public void put(ByteBuffer out, LongToIntFunction layers) {
        put(out, layers, Videos.NONE);
    }

    /// Writes this instance's [#STRIDE] bytes at `out`'s position, its face keys turned into layers
    /// by `layers` and its video into a slot by `videos`. The video shows only with its overlay's
    /// layer there.
    public void put(ByteBuffer out, LongToIntFunction layers, Videos videos) {
        model.putRows(out, 3);
        out.putFloat(look.red()).putFloat(look.green()).putFloat(look.blue()).putFloat(look.gold() ? 1 : 0);
        out.putFloat(hover).putFloat(selected).putFloat(mark).putFloat(look.seed() & 0xFFFF);
        out.putFloat(layer(look.face(), layers)).putFloat(layer(look.back(), layers))
                .putFloat(look.marks().packedPower()).putFloat(look.marks().packedArmor());
        surface.put(out);
        var premium = look.premium();
        float overlay = premium.present() ? layer(premium.overlay(), layers) : -1;
        int slot = premium.present() && overlay >= 0 ? videos.slot(premium.video()) : -1;
        float amount = slot >= 0 ? videos.amount(premium.video()) : 0;
        out.putFloat(slot >= 0 ? overlay : -1).putFloat(slot).putFloat(amount).putFloat(premium.present() ? 1 : 0);
    }

    /// `instances` packed in order, in native byte order, flipped for reading; no composed faces.
    public static ByteBuffer pack(List<CardInstance> instances) {
        return pack(instances, _ -> -1);
    }

    /// `instances` packed in order, in native byte order, flipped for reading; face keys turned into
    /// layers of the face texture array by `layers` (`-1` for none).
    public static ByteBuffer pack(List<CardInstance> instances, LongToIntFunction layers) {
        return pack(instances, layers, Videos.NONE);
    }

    /// `instances` packed in order, in native byte order, flipped for reading; face keys turned into
    /// layers by `layers`, videos into slots by `videos`.
    public static ByteBuffer pack(List<CardInstance> instances, LongToIntFunction layers, Videos videos) {
        var out = ByteBuffer.allocate(Math.max(1, instances.size()) * STRIDE).order(ByteOrder.nativeOrder());
        instances.forEach(instance -> instance.put(out, layers, videos));
        return out.flip();
    }

    private static float layer(long key, LongToIntFunction layers) {
        return key == CardLook.NO_FACE ? -1 : layers.applyAsInt(key);
    }
}
