package io.github.digitalsmile.tavern.render.card;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardMeshTest {

    private static final float EPSILON = 1e-5f;

    @Test
    void holdsTheDeclaredVertices() {
        var vertices = CardMesh.vertices();
        assertEquals(CardMesh.VERTICES * CardMesh.STRIDE, vertices.remaining());
        assertEquals(0, CardMesh.VERTICES % 3);
        assertEquals(4 * (CardMesh.CORNER_SEGMENTS + 1), CardMesh.outline().size());
    }

    @Test
    void fitsTheCardsBox() {
        var vertices = CardMesh.vertices();
        var maxX = 0f;
        var maxY = 0f;
        for (var i = 0; i < CardMesh.VERTICES; i++) {
            var p = position(vertices, i);
            maxX = Math.max(maxX, Math.abs(p.x()));
            maxY = Math.max(maxY, Math.abs(p.y()));
            assertEquals(CardMesh.THICKNESS / 2, Math.abs(p.z()), EPSILON);
        }
        assertEquals(CardMesh.WIDTH / 2, maxX, EPSILON);
        assertEquals(CardMesh.HEIGHT / 2, maxY, EPSILON);
    }

    /// Back faces are culled with counter-clockwise fronts, so every triangle's winding has to agree
    /// with the normal it is lit by.
    @Test
    void everyTriangleIsWoundOutwards() {
        var vertices = CardMesh.vertices();
        for (var i = 0; i < CardMesh.VERTICES; i += 3) {
            var a = position(vertices, i);
            var b = position(vertices, i + 1);
            var c = position(vertices, i + 2);
            var winding = b.minus(a).cross(c.minus(a));
            assertTrue(winding.dot(normal(vertices, i)) > 0, "triangle " + i / 3);
        }
    }

    @Test
    void facesCarryTheirSurfaceCoordinates() {
        var vertices = CardMesh.vertices();
        var fronts = 0;
        var backs = 0;
        for (var i = 0; i < CardMesh.VERTICES; i++) {
            var surface = surface(vertices, i);
            var p = position(vertices, i);
            if (surface.z() == 1) {
                fronts++;
                assertEquals((p.x() + CardMesh.WIDTH / 2) / CardMesh.WIDTH, surface.x(), EPSILON);
                assertEquals(1 - (p.y() + CardMesh.HEIGHT / 2) / CardMesh.HEIGHT, surface.y(), EPSILON);
                assertTrue(p.z() > 0);
            } else if (surface.z() == -1) {
                backs++;
                // Mirrored, so the back reads right from behind.
                assertEquals(1 - (p.x() + CardMesh.WIDTH / 2) / CardMesh.WIDTH, surface.x(), EPSILON);
                assertTrue(p.z() < 0);
            } else {
                assertEquals(0, surface.z());
                assertEquals(0, normal(vertices, i).z());
            }
        }
        assertEquals(fronts, backs);
    }

    private static Vec3 position(ByteBuffer vertices, int index) {
        return read(vertices, index, 0);
    }

    private static Vec3 normal(ByteBuffer vertices, int index) {
        return read(vertices, index, 12);
    }

    private static Vec3 surface(ByteBuffer vertices, int index) {
        return read(vertices, index, 24);
    }

    private static Vec3 read(ByteBuffer vertices, int index, int offset) {
        var at = index * CardMesh.STRIDE + offset;
        return new Vec3(vertices.getFloat(at), vertices.getFloat(at + 4), vertices.getFloat(at + 8));
    }
}
