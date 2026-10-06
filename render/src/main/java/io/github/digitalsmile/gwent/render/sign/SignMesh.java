package io.github.digitalsmile.gwent.render.sign;

import io.github.digitalsmile.gwent.render.math.Vec3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/// The shapes of the board's signs (ADR 0056) in one vertex buffer: prisms extruded from an outline
/// on the table, each a range of vertices.
///
/// Each vertex is a position, a normal and a paint slot (0, 1 or 2: which of an instance's three
/// paints colours it), seven floats ([#STRIDE] bytes). Shapes are unit-sized: an instance's model
/// matrix scales them uniformly, so their normals stay true. Triangles are counter-clockwise seen
/// from outside; x is across the table and -z away from the viewer, as on the board.
public final class SignMesh {

    public static final int STRIDE = 28;
    static final int FLOATS = STRIDE / Float.BYTES;
    static final int SEGMENTS = 40;

    /// Paint slots.
    static final int A = 0;
    static final int B = 1;
    static final int C = 2;

    /// How thick each flat shape is, in its own units (its half-width is 1).
    static final float PLATE_THICKNESS = 0.14f;
    static final float TILE_THICKNESS = 0.25f;
    static final float DIAMOND_THICKNESS = 0.2f;
    static final float CROWN_THICKNESS = 0.22f;
    /// The coin's half thickness: it is centred on its origin, so it can turn over in place.
    static final float COIN_HALF = 0.11f;
    /// The coin's glow ring, around a coin of radius 1.
    static final float RING_INNER = 1.06f;
    static final float RING_OUTER = 1.32f;

    /// A shape, its vertices from `first`, `count` of them.
    public record Range(int first, int count) {
    }

    private static final Data DATA = build();

    private SignMesh() {
    }

    /// The vertex range of `shape`.
    public static Range range(SignShape shape) {
        return DATA.ranges.get(shape);
    }

    /// How many vertices [#vertices] holds.
    public static int vertexCount() {
        return DATA.floats.length / FLOATS;
    }

    /// Every shape's triangles, in native byte order, flipped for reading.
    public static ByteBuffer vertices() {
        var out = ByteBuffer.allocate(DATA.floats.length * Float.BYTES).order(ByteOrder.nativeOrder());
        for (float value : DATA.floats) {
            out.putFloat(value);
        }
        return out.flip();
    }

    /// The top of `shape` above its origin, in its own units: where a count lies on it.
    public static float top(SignShape shape) {
        return switch (shape) {
            case COIN -> COIN_HALF;
            case RING -> 0;
            case PLATE -> PLATE_THICKNESS;
            case TILE -> TILE_THICKNESS;
            case DIAMOND -> DIAMOND_THICKNESS;
            case CROWN -> CROWN_THICKNESS * 1.3f;
        };
    }

    /// A point of an outline on the table: `x` across, `z` towards the viewer.
    record Point(float x, float z) {
    }

    private record Data(float[] floats, Map<SignShape, Range> ranges) {
    }

    private static Data build() {
        var out = new ArrayList<Float>();
        var ranges = new EnumMap<SignShape, Range>(SignShape.class);
        for (var shape : SignShape.values()) {
            int first = out.size() / FLOATS;
            switch (shape) {
                case COIN -> prism(out, circle(1, SEGMENTS), -COIN_HALF, COIN_HALF, A, C, B, true);
                case RING -> ring(out, RING_INNER, RING_OUTER, A);
                case PLATE -> prism(out, roundedRect(1, 0.62f, 0.28f), 0, PLATE_THICKNESS, A, B, B, false);
                case TILE -> prism(out, circle(1, 8), 0, TILE_THICKNESS, A, B, B, false);
                case DIAMOND -> prism(out, List.of(new Point(0, 1), new Point(1, 0), new Point(0, -1), new Point(-1, 0)),
                        0, DIAMOND_THICKNESS, A, B, B, false);
                case CROWN -> crown(out);
            }
            ranges.put(shape, new Range(first, out.size() / FLOATS - first));
        }
        var floats = new float[out.size()];
        for (int i = 0; i < floats.length; i++) {
            floats[i] = out.get(i);
        }
        return new Data(floats, ranges);
    }

    /// Three spikes over a band, the gem on the band: convex pieces, overlapping. The spikes are paint
    /// A, the band B, the gem C; the band stands a little prouder than the spikes, the gem prouder
    /// still.
    private static void crown(List<Float> out) {
        float base = 0.35f;
        float t = CROWN_THICKNESS;
        prism(out, List.of(new Point(-1, base), new Point(0, base), new Point(-1, -0.65f)), 0, t, A, A, A, false);
        prism(out, List.of(new Point(-0.55f, base), new Point(0.55f, base), new Point(0, -0.85f)), 0, t, A, A, A, false);
        prism(out, List.of(new Point(0, base), new Point(1, base), new Point(1, -0.65f)), 0, t, A, A, A, false);
        prism(out, List.of(new Point(-1, 0.8f), new Point(1, 0.8f), new Point(1, base), new Point(-1, base)), 0, t * 1.15f,
                B, B, B, false);
        var gem = new ArrayList<Point>();
        for (var point : circle(0.2f, 6)) {
            gem.add(new Point(point.x(), point.z() + 0.57f));
        }
        prism(out, gem, 0, t * 1.3f, C, C, C, false);
    }

    /// `count` points on a circle of `radius`, counter-clockwise seen from above.
    static List<Point> circle(float radius, int count) {
        var points = new ArrayList<Point>(count);
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * i / count + Math.PI / count;
            points.add(new Point((float) (radius * Math.cos(angle)), (float) (-radius * Math.sin(angle))));
        }
        return points;
    }

    /// A rectangle of half-sizes `halfWidth` × `halfDepth` with corners of `radius`.
    static List<Point> roundedRect(float halfWidth, float halfDepth, float radius) {
        var points = new ArrayList<Point>();
        int steps = 6;
        float[][] centres = {{halfWidth - radius, -(halfDepth - radius)}, {-(halfWidth - radius), -(halfDepth - radius)},
                {-(halfWidth - radius), halfDepth - radius}, {halfWidth - radius, halfDepth - radius}};
        for (int corner = 0; corner < 4; corner++) {
            for (int i = 0; i <= steps; i++) {
                double angle = Math.PI / 2 * (corner + i / (double) steps);
                points.add(new Point((float) (centres[corner][0] + radius * Math.cos(angle)),
                        (float) (centres[corner][1] - radius * Math.sin(angle))));
            }
        }
        return points;
    }

    /// The convex `outline` (counter-clockwise seen from above) extruded from `y0` to `y1`: its top in
    /// paint `top`, its sides in `side`, its bottom in `bottom`; `smooth` sides take the normal of a
    /// circle.
    static void prism(List<Float> out, List<Point> outline, float y0, float y1, int top, int side, int bottom,
                      boolean smooth) {
        float cx = 0;
        float cz = 0;
        for (var point : outline) {
            cx += point.x() / outline.size();
            cz += point.z() / outline.size();
        }
        var centreTop = new Vec3(cx, y1, cz);
        var centreBottom = new Vec3(cx, y0, cz);
        for (int i = 0; i < outline.size(); i++) {
            var a = outline.get(i);
            var b = outline.get((i + 1) % outline.size());
            vertex(out, centreTop, Vec3.UP, top);
            vertex(out, new Vec3(a.x(), y1, a.z()), Vec3.UP, top);
            vertex(out, new Vec3(b.x(), y1, b.z()), Vec3.UP, top);
            var down = new Vec3(0, -1, 0);
            vertex(out, centreBottom, down, bottom);
            vertex(out, new Vec3(b.x(), y0, b.z()), down, bottom);
            vertex(out, new Vec3(a.x(), y0, a.z()), down, bottom);
            float dx = b.x() - a.x();
            float dz = b.z() - a.z();
            var flat = new Vec3(-dz, 0, dx).normalized();
            var na = smooth ? new Vec3(a.x() - cx, 0, a.z() - cz).normalized() : flat;
            var nb = smooth ? new Vec3(b.x() - cx, 0, b.z() - cz).normalized() : flat;
            var a0 = new Vec3(a.x(), y0, a.z());
            var b0 = new Vec3(b.x(), y0, b.z());
            var b1 = new Vec3(b.x(), y1, b.z());
            var a1 = new Vec3(a.x(), y1, a.z());
            vertex(out, a0, na, side);
            vertex(out, b0, nb, side);
            vertex(out, b1, nb, side);
            vertex(out, a0, na, side);
            vertex(out, b1, nb, side);
            vertex(out, a1, na, side);
        }
    }

    /// A flat ring at y = 0 facing up, from `inner` to `outer`.
    private static void ring(List<Float> out, float inner, float outer, int slot) {
        var in = circle(inner, SEGMENTS);
        var outside = circle(outer, SEGMENTS);
        for (int i = 0; i < SEGMENTS; i++) {
            int j = (i + 1) % SEGMENTS;
            var a = new Vec3(in.get(i).x(), 0, in.get(i).z());
            var b = new Vec3(outside.get(i).x(), 0, outside.get(i).z());
            var c = new Vec3(outside.get(j).x(), 0, outside.get(j).z());
            var d = new Vec3(in.get(j).x(), 0, in.get(j).z());
            for (var corner : new Vec3[]{a, b, c, a, c, d}) {
                vertex(out, corner, Vec3.UP, slot);
            }
        }
    }

    private static void vertex(List<Float> out, Vec3 position, Vec3 normal, int slot) {
        out.add(position.x());
        out.add(position.y());
        out.add(position.z());
        out.add(normal.x());
        out.add(normal.y());
        out.add(normal.z());
        out.add((float) slot);
    }
}
