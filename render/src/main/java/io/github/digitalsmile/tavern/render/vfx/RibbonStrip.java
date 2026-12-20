package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.List;

/// Ribbons as triangles facing the eye (ADR 0064): the vertex data `ribbon.vert` reads, [#FLOATS]
/// floats per vertex — position, premultiplied light with alpha 0 (additive), and (u, v): u from
/// tail 0 to head 1, v across from -1 to 1.
public final class RibbonStrip {

    /// Floats per vertex.
    public static final int FLOATS = 9;
    /// Vertices per segment between two points: two triangles.
    public static final int SEGMENT = 6;

    private RibbonStrip() {
    }

    /// How many vertices `paths` make.
    public static int vertices(List<RibbonPath> paths) {
        return paths.stream().mapToInt(path -> (path.points().size() - 1) * SEGMENT).sum();
    }

    /// The vertices of `paths` seen from `eye`, in order. Each point is widened across the ribbon and
    /// across the line of sight; the width grows from the tail to the head, the light too.
    public static float[] build(List<RibbonPath> paths, Vec3 eye) {
        var out = new float[vertices(paths) * FLOATS];
        int at = 0;
        for (var path : paths) {
            var points = path.points();
            int n = points.size();
            var left = new Vec3[n];
            var right = new Vec3[n];
            var light = new float[n];
            for (int i = 0; i < n; i++) {
                var p = points.get(i);
                var along = points.get(Math.min(n - 1, i + 1)).minus(points.get(Math.max(0, i - 1)));
                var side = along.cross(eye.minus(p));
                side = side.length() > 1e-6f ? side.normalized() : Vec3.UP;
                float u = i / (float) (n - 1);
                var half = side.times(path.width() * u / 2);
                left[i] = p.minus(half);
                right[i] = p.plus(half);
                light[i] = (float) Math.pow(u, 1.5) * path.fade();
            }
            for (int i = 0; i < n - 1; i++) {
                float u0 = i / (float) (n - 1);
                float u1 = (i + 1) / (float) (n - 1);
                at = put(out, at, left[i], path.colour(), light[i], u0, -1);
                at = put(out, at, right[i], path.colour(), light[i], u0, 1);
                at = put(out, at, right[i + 1], path.colour(), light[i + 1], u1, 1);
                at = put(out, at, left[i], path.colour(), light[i], u0, -1);
                at = put(out, at, right[i + 1], path.colour(), light[i + 1], u1, 1);
                at = put(out, at, left[i + 1], path.colour(), light[i + 1], u1, -1);
            }
        }
        return out;
    }

    private static int put(float[] out, int at, Vec3 p, Vec3 colour, float light, float u, float v) {
        out[at++] = p.x();
        out[at++] = p.y();
        out[at++] = p.z();
        out[at++] = colour.x() * light;
        out[at++] = colour.y() * light;
        out[at++] = colour.z() * light;
        out[at++] = 0;
        out[at++] = u;
        out[at++] = v;
        return at;
    }
}
