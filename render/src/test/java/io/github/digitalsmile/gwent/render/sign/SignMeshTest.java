package io.github.digitalsmile.gwent.render.sign;

import io.github.digitalsmile.gwent.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The signs' meshes: every shape a whole run of triangles, wound so the outside faces out (the
/// pipelines cull back faces), its normals pointing out and its paint slots A, B and C.
class SignMeshTest {

    private static final int FLOATS = SignMesh.STRIDE / Float.BYTES;

    @Test
    void theShapesTileTheBufferInTriangles() {
        int next = 0;
        for (var shape : SignShape.values()) {
            var range = SignMesh.range(shape);
            assertEquals(next, range.first(), shape + " follows the one before");
            assertTrue(range.count() > 0 && range.count() % 3 == 0, shape + " is triangles");
            next += range.count();
        }
        assertEquals(SignMesh.vertexCount(), next);
        assertEquals(SignMesh.vertexCount() * SignMesh.STRIDE, SignMesh.vertices().remaining());
    }

    @Test
    void everyTriangleFacesTheWayItsNormalPoints() {
        var data = SignMesh.vertices();
        for (int vertex = 0; vertex < SignMesh.vertexCount(); vertex += 3) {
            var a = position(data, vertex);
            var b = position(data, vertex + 1);
            var c = position(data, vertex + 2);
            var winding = b.minus(a).cross(c.minus(a));
            var normal = normal(data, vertex).plus(normal(data, vertex + 1)).plus(normal(data, vertex + 2));
            assertTrue(winding.dot(normal) > 0, "triangle " + vertex / 3 + " is counter-clockwise from outside");
        }
    }

    @Test
    void everyShapeIsPaintedFromItsSlots() {
        var data = SignMesh.vertices();
        var coin = new HashSet<Float>();
        var range = SignMesh.range(SignShape.COIN);
        for (int vertex = range.first(); vertex < range.first() + range.count(); vertex++) {
            coin.add(data.getFloat((vertex * FLOATS + 6) * Float.BYTES));
        }
        assertEquals(3, coin.size(), "the coin's top, bottom and rim");
        for (int vertex = 0; vertex < SignMesh.vertexCount(); vertex++) {
            float slot = data.getFloat((vertex * FLOATS + 6) * Float.BYTES);
            assertTrue(slot == 0 || slot == 1 || slot == 2);
        }
    }

    @Test
    void theCoinTurnsOverInPlaceAndCountsLieOnTheTops() {
        var data = SignMesh.vertices();
        var range = SignMesh.range(SignShape.COIN);
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;
        for (int vertex = range.first(); vertex < range.first() + range.count(); vertex++) {
            float y = position(data, vertex).y();
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        assertEquals(-high, low, 1e-6, "centred on its origin");
        assertEquals(SignMesh.top(SignShape.COIN), high, 1e-6);
        assertEquals(SignMesh.PLATE_THICKNESS, SignMesh.top(SignShape.PLATE));
    }

    private static Vec3 position(ByteBuffer data, int vertex) {
        int at = vertex * SignMesh.STRIDE;
        return new Vec3(data.getFloat(at), data.getFloat(at + 4), data.getFloat(at + 8));
    }

    private static Vec3 normal(ByteBuffer data, int vertex) {
        int at = vertex * SignMesh.STRIDE + 12;
        return new Vec3(data.getFloat(at), data.getFloat(at + 4), data.getFloat(at + 8));
    }
}
