package io.github.digitalsmile.gwent.render.card;

/// How a card's face is drawn until the face cache exists (plan section 6, M3): the faction tint
/// of its art window, its frame (gold or bronze), and a pattern seed so neighbours differ.
///
/// The scene sees this, never a card definition: `:render` sees events, not rules (plan section 4).
///
/// @param tint 0xRRGGBB
/// @param gold a gold frame, else bronze
/// @param seed any number; the art window's pattern follows it
public record CardLook(int tint, boolean gold, int seed) {

    public CardLook {
        if ((tint & ~0xFFFFFF) != 0) {
            throw new IllegalArgumentException("tint is 0xRRGGBB: " + Integer.toHexString(tint));
        }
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
