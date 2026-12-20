package io.github.digitalsmile.tavern.render.card;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/// The one card mesh every card is an instance of (plan section 6, "Cards"): a thin box with rounded
/// corners, centred on the origin, its face towards +z and its top towards +y.
///
/// The width over the height is the card art's aspect, 0.697 (ADR 0016), and a card is one world
/// unit tall. Triangles are counter-clockwise seen from outside, so the pipeline culls back faces.
///
/// Each vertex is a position, a normal and a surface coordinate `(u, v, face)`, 36 bytes: `u, v`
/// run 0..1 over the face from its top left, and `face` is 1 on the front, -1 on the back (whose `u`
/// is mirrored, so it reads right from behind) and 0 on the rim.
public final class CardMesh {

    public static final float WIDTH = 0.697f;
    public static final float HEIGHT = 1f;
    public static final float THICKNESS = 0.012f;
    public static final float CORNER_RADIUS = 0.045f;
    public static final int CORNER_SEGMENTS = 6;

    /// Bytes per vertex: position, normal and surface, three floats each.
    public static final int STRIDE = 36;

    private static final int OUTLINE = 4 * (CORNER_SEGMENTS + 1);

    /// Front fan, back fan, and two triangles per rim segment.
    public static final int VERTICES = (OUTLINE * 3) * 2 + OUTLINE * 6;

    private CardMesh() {
    }

    /// The rounded outline in the xy plane, counter-clockwise from the top of the right edge.
    public static List<float[]> outline() {
        var points = new ArrayList<float[]>(OUTLINE);
        var halfWidth = WIDTH / 2 - CORNER_RADIUS;
        var halfHeight = HEIGHT / 2 - CORNER_RADIUS;
        // Corner centres counter-clockwise from the top right, each swept through its quarter.
        float[][] centres = {{halfWidth, halfHeight}, {-halfWidth, halfHeight}, {-halfWidth, -halfHeight},
                {halfWidth, -halfHeight}};
        for (var corner = 0; corner < 4; corner++) {
            for (var step = 0; step <= CORNER_SEGMENTS; step++) {
                var angle = Math.PI / 2 * (corner + (double) step / CORNER_SEGMENTS);
                points.add(new float[] {
                        centres[corner][0] + (float) (Math.cos(angle) * CORNER_RADIUS),
                        centres[corner][1] + (float) (Math.sin(angle) * CORNER_RADIUS)});
            }
        }
        return points;
    }

    /// The vertices of [#VERTICES] triangles' corners, packed as [#STRIDE] bytes each in native
    /// order, flipped for reading.
    public static ByteBuffer vertices() {
        var out = ByteBuffer.allocate(VERTICES * STRIDE).order(ByteOrder.nativeOrder());
        var outline = outline();
        var front = THICKNESS / 2;
        var back = -THICKNESS / 2;
        for (var i = 0; i < OUTLINE; i++) {
            var a = outline.get(i);
            var b = outline.get((i + 1) % OUTLINE);
            // Front: a fan from the centre, counter-clockwise seen from +z.
            face(out, 0, 0, front, 1);
            face(out, a[0], a[1], front, 1);
            face(out, b[0], b[1], front, 1);
            // Back: the same fan wound the other way, seen from -z.
            face(out, 0, 0, back, -1);
            face(out, b[0], b[1], back, -1);
            face(out, a[0], a[1], back, -1);
            // Rim: the quad between the two outlines, facing out of the segment.
            var nx = b[1] - a[1];
            var ny = -(b[0] - a[0]);
            var length = (float) Math.hypot(nx, ny);
            nx /= length;
            ny /= length;
            rim(out, a, back, nx, ny);
            rim(out, b, back, nx, ny);
            rim(out, b, front, nx, ny);
            rim(out, a, back, nx, ny);
            rim(out, b, front, nx, ny);
            rim(out, a, front, nx, ny);
        }
        return out.flip();
    }

    private static void face(ByteBuffer out, float x, float y, float z, float side) {
        var u = (x + WIDTH / 2) / WIDTH;
        out.putFloat(x).putFloat(y).putFloat(z);
        out.putFloat(0).putFloat(0).putFloat(side);
        out.putFloat(side > 0 ? u : 1 - u).putFloat(1 - (y + HEIGHT / 2) / HEIGHT).putFloat(side);
    }

    private static void rim(ByteBuffer out, float[] point, float z, float nx, float ny) {
        out.putFloat(point[0]).putFloat(point[1]).putFloat(z);
        out.putFloat(nx).putFloat(ny).putFloat(0);
        out.putFloat(0).putFloat(0).putFloat(0);
    }
}
