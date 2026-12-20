package io.github.digitalsmile.tavern.render.board;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

/// The frame's rail for a board with art (ADR 0117; board-art.md 2.4, "the frame is geometry, not
/// paint"): the blockout's four rails, the two side rails cut at the centre line, so each half wears
/// its own board's frame material. The near half's three boxes come first, then the far half's.
///
/// Each vertex has its position, normal, tangent and bitangent (the directions u and v grow in), and
/// its u and v in world units: u along the rail's length on its top and long sides, across it on its
/// ends; v across the top, down the sides. `rail.frag` divides them by the board's tile. A vertex is
/// [#STRIDE] bytes; a box is five faces (no bottom) of two triangles, counter-clockwise from outside.
public final class RailMesh {

    public static final int STRIDE = 56;
    /// Vertices per box.
    static final int BOX_VERTICES = 30;
    /// Vertices per half: three boxes.
    public static final int HALF_VERTICES = 3 * BOX_VERTICES;

    private static final Vec3 X = new Vec3(1, 0, 0);
    private static final Vec3 Z = new Vec3(0, 0, 1);
    private static final Vec3 DOWN = new Vec3(0, -1, 0);

    private RailMesh() {
    }

    /// One box of a half's rail.
    public record Box(Vec3 min, Vec3 max) {

        /// Whether it runs along x (the near and far rails) rather than z (the side rails).
        public boolean alongX() {
            return max.x() - min.x() >= max.z() - min.z();
        }
    }

    /// The near half's boxes (`near`), or the far half's: the end rail with its corners, then the
    /// left and right side rails from the centre line.
    public static List<Box> boxes(boolean near) {
        float w = BoardLayout.HALF_WIDTH;
        float d = BoardLayout.HALF_DEPTH;
        float r = BoardLayout.FRAME_RAIL;
        float bottom = BlockoutMesh.TABLE_TOP;
        float top = BoardLayout.FRAME_RAIL_TOP;
        return near
                ? List.of(new Box(new Vec3(-w - r, bottom, d), new Vec3(w + r, top, d + r)),
                        new Box(new Vec3(-w - r, bottom, 0), new Vec3(-w, top, d)),
                        new Box(new Vec3(w, bottom, 0), new Vec3(w + r, top, d)))
                : List.of(new Box(new Vec3(-w - r, bottom, -d - r), new Vec3(w + r, top, -d)),
                        new Box(new Vec3(-w - r, bottom, -d), new Vec3(-w, top, 0)),
                        new Box(new Vec3(w, bottom, -d), new Vec3(w + r, top, 0)));
    }

    /// Both halves' triangles, near first, in native byte order, flipped for reading.
    public static ByteBuffer vertices() {
        var out = ByteBuffer.allocate(2 * HALF_VERTICES * STRIDE).order(ByteOrder.nativeOrder());
        for (boolean near : new boolean[]{true, false}) {
            for (var box : boxes(near)) {
                box(out, box);
            }
        }
        return out.flip();
    }

    /// How many vertices [#vertices] holds.
    public static int vertexCount() {
        return 2 * HALF_VERTICES;
    }

    private static void box(ByteBuffer out, Box box) {
        float x0 = box.min().x();
        float y0 = box.min().y();
        float z0 = box.min().z();
        float x1 = box.max().x();
        float y1 = box.max().y();
        float z1 = box.max().z();
        // The top runs along the rail; a side's u runs along its own width, which is the rail's
        // length on the long sides and across it on the ends.
        face(out, new Vec3(0, 1, 0), box.alongX() ? X : Z, box.alongX() ? Z : X,
                new Vec3(x0, y1, z1), new Vec3(x1, y1, z1), new Vec3(x1, y1, z0), new Vec3(x0, y1, z0));
        face(out, new Vec3(0, 0, 1), X, DOWN,
                new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), new Vec3(x0, y1, z1));
        face(out, new Vec3(0, 0, -1), X, DOWN,
                new Vec3(x1, y0, z0), new Vec3(x0, y0, z0), new Vec3(x0, y1, z0), new Vec3(x1, y1, z0));
        face(out, new Vec3(1, 0, 0), Z, DOWN,
                new Vec3(x1, y0, z1), new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), new Vec3(x1, y1, z1));
        face(out, new Vec3(-1, 0, 0), Z, DOWN,
                new Vec3(x0, y0, z0), new Vec3(x0, y0, z1), new Vec3(x0, y1, z1), new Vec3(x0, y1, z0));
    }

    private static void face(ByteBuffer out, Vec3 normal, Vec3 tangent, Vec3 bitangent, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        for (var corner : new Vec3[]{a, b, c, a, c, d}) {
            out.putFloat(corner.x()).putFloat(corner.y()).putFloat(corner.z());
            out.putFloat(normal.x()).putFloat(normal.y()).putFloat(normal.z());
            out.putFloat(tangent.x()).putFloat(tangent.y()).putFloat(tangent.z());
            out.putFloat(bitangent.x()).putFloat(bitangent.y()).putFloat(bitangent.z());
            out.putFloat(corner.dot(tangent)).putFloat(corner.dot(bitangent));
        }
    }
}
