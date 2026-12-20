package io.github.digitalsmile.tavern.render.board;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Objects;

/// The blockout board's frame (ADR 0052; design system 2.4, "a blockout board for the vertical
/// slice"): a table slab under the play surface, wide enough for the piles, the hands and the signs'
/// column (ADR 0056), and four rails around the surface. Boxes of flat colour that catch the light
/// and the shadows, standing in for the boards' pictures (ADR 0117) while a table has none on the GPU.
///
/// Each vertex is a position, a normal and a colour, three floats each ([#STRIDE] bytes); every box
/// is six faces less its bottom, two triangles each, counter-clockwise seen from outside.
public final class BlockoutMesh {

    public static final int STRIDE = 36;
    /// Vertices per box: five faces of two triangles.
    static final int BOX_VERTICES = 30;

    /// The table's top, just under the play surface so the two never fight for depth.
    public static final float TABLE_TOP = -0.004f;
    static final float TABLE_BOTTOM = -0.35f;
    static final float TABLE_HALF_WIDTH = BoardLayout.TABLE_HALF_WIDTH;
    static final float TABLE_HALF_DEPTH = BoardLayout.HAND_Z + 0.65f;
    static final float RAIL = BoardLayout.FRAME_RAIL;
    static final float RAIL_TOP = BoardLayout.FRAME_RAIL_TOP;
    static final Vec3 TABLE = new Vec3(0.17f, 0.12f, 0.08f);
    static final Vec3 WOOD = new Vec3(0.38f, 0.26f, 0.15f);

    private BlockoutMesh() {
    }

    /// One box of the frame.
    public record Box(Vec3 min, Vec3 max, Vec3 colour) {

        public Box {
            Objects.requireNonNull(min, "min");
            Objects.requireNonNull(max, "max");
            Objects.requireNonNull(colour, "colour");
            if (!(min.x() < max.x() && min.y() < max.y() && min.z() < max.z())) {
                throw new IllegalArgumentException("an empty box " + min + " to " + max);
            }
        }
    }

    /// The table and the four rails.
    public static List<Box> boxes() {
        float w = BoardLayout.HALF_WIDTH;
        float d = BoardLayout.HALF_DEPTH;
        return List.of(
                new Box(new Vec3(-TABLE_HALF_WIDTH, TABLE_BOTTOM, -TABLE_HALF_DEPTH),
                        new Vec3(TABLE_HALF_WIDTH, TABLE_TOP, TABLE_HALF_DEPTH), TABLE),
                new Box(new Vec3(-w - RAIL, TABLE_TOP, d), new Vec3(w + RAIL, RAIL_TOP, d + RAIL), WOOD),
                new Box(new Vec3(-w - RAIL, TABLE_TOP, -d - RAIL), new Vec3(w + RAIL, RAIL_TOP, -d), WOOD),
                new Box(new Vec3(-w - RAIL, TABLE_TOP, -d), new Vec3(-w, RAIL_TOP, d), WOOD),
                new Box(new Vec3(w, TABLE_TOP, -d), new Vec3(w + RAIL, RAIL_TOP, d), WOOD));
    }

    /// How many vertices [#vertices] holds.
    public static int vertexCount() {
        return boxes().size() * BOX_VERTICES;
    }

    /// Every box's triangles, in native byte order, flipped for reading.
    public static ByteBuffer vertices() {
        var boxes = boxes();
        var out = ByteBuffer.allocate(boxes.size() * BOX_VERTICES * STRIDE).order(ByteOrder.nativeOrder());
        for (var box : boxes) {
            box(out, box);
        }
        return out.flip();
    }

    private static void box(ByteBuffer out, Box box) {
        float x0 = box.min().x();
        float y0 = box.min().y();
        float z0 = box.min().z();
        float x1 = box.max().x();
        float y1 = box.max().y();
        float z1 = box.max().z();
        // Each face: its four corners counter-clockwise seen from outside, and its normal.
        face(out, box.colour(), new Vec3(0, 1, 0),
                new Vec3(x0, y1, z1), new Vec3(x1, y1, z1), new Vec3(x1, y1, z0), new Vec3(x0, y1, z0));
        face(out, box.colour(), new Vec3(0, 0, 1),
                new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), new Vec3(x0, y1, z1));
        face(out, box.colour(), new Vec3(0, 0, -1),
                new Vec3(x1, y0, z0), new Vec3(x0, y0, z0), new Vec3(x0, y1, z0), new Vec3(x1, y1, z0));
        face(out, box.colour(), new Vec3(1, 0, 0),
                new Vec3(x1, y0, z1), new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), new Vec3(x1, y1, z1));
        face(out, box.colour(), new Vec3(-1, 0, 0),
                new Vec3(x0, y0, z0), new Vec3(x0, y0, z1), new Vec3(x0, y1, z1), new Vec3(x0, y1, z0));
    }

    private static void face(ByteBuffer out, Vec3 colour, Vec3 normal, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        for (var corner : new Vec3[]{a, b, c, a, c, d}) {
            out.putFloat(corner.x()).putFloat(corner.y()).putFloat(corner.z());
            out.putFloat(normal.x()).putFloat(normal.y()).putFloat(normal.z());
            out.putFloat(colour.x()).putFloat(colour.y()).putFloat(colour.z());
        }
    }
}
