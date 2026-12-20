package io.github.digitalsmile.tavern.render.board.art;

/// How a prepared ground plate lies on the table (board-art.md 4): one mapping for all ten. A plate
/// is a half-board seen from straight above, [#WIDTH] × [#DEPTH] world units, centred on x, its top
/// edge on the centre line; the player's half runs towards +z, the far half is the same quad turned
/// 180° about the origin. `ground.vert` maps a corner the same way.
///
/// The plate's normal map is in OpenGL's layout: +X right in the picture, +Y up it. On the near half
/// the picture's right is world +x and its up is world −z; on the far half both turn.
public final class GroundMapping {

    /// Pixels of a 2752 × 1536 plate to a world unit (a card's height).
    public static final float PIXELS_PER_UNIT = 191.11f;
    /// The plate's size in world units: 2752 and 1536 pixels.
    public static final float WIDTH = 14.4f;
    public static final float DEPTH = 8.04f;

    private GroundMapping() {
    }

    /// Where the world point `(x, z)` on the table lies in its half's plate: u right, v down, 0..1
    /// over the plate (outside it beyond its edges). The near half holds z ≥ 0.
    public static float[] uv(float x, float z) {
        float side = z >= 0 ? 1 : -1;
        return new float[]{(side * x + WIDTH / 2) / WIDTH, side * z / DEPTH};
    }

    /// The world z of the plate's pixel row `py` on the near half.
    public static float z(float py) {
        return py / PIXELS_PER_UNIT;
    }

    /// The world x of the plate's pixel column `px` on the near half.
    public static float x(float px) {
        return px / PIXELS_PER_UNIT - WIDTH / 2;
    }
}
