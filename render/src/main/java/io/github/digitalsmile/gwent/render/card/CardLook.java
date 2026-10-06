package io.github.digitalsmile.gwent.render.card;

/// How a card is drawn: the procedural face (plan section 6, M3) of the faction tint in its art
/// window, its frame (gold or bronze) and a pattern seed so neighbours differ; over it, the composed
/// face and back of the face cache (ADR 0049), named by opaque keys the
/// [io.github.digitalsmile.gwent.render.face.FaceProvider] understands.
///
/// The scene sees this, never a card definition: `:render` sees events, not rules (plan section 4).
///
/// @param tint 0xRRGGBB
/// @param gold a gold frame, else bronze
/// @param seed any number; the art window's pattern follows it
/// @param face the key of the composed front, [#NO_FACE] for the procedural face alone
/// @param back the key of the composed back, [#NO_FACE] for the procedural back alone
public record CardLook(int tint, boolean gold, int seed, long face, long back) {

    /// No composed face: the procedural one shows.
    public static final long NO_FACE = 0;

    public CardLook {
        if ((tint & ~0xFFFFFF) != 0) {
            throw new IllegalArgumentException("tint is 0xRRGGBB: " + Integer.toHexString(tint));
        }
    }

    /// A procedural face and back alone.
    public CardLook(int tint, boolean gold, int seed) {
        this(tint, gold, seed, NO_FACE, NO_FACE);
    }

    public float red() {
        return ((tint >> 16) & 0xFF) / 255f;
    }

    public float green() {
        return ((tint >> 8) & 0xFF) / 255f;
    }

    public float blue() {
        return (tint & 0xFF) / 255f;
    }
}
