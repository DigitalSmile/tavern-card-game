package io.github.digitalsmile.tavern.render.board;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockoutMeshTest {

    @Test
    void everyTriangleFacesItsNormal() {
        var vertices = BlockoutMesh.vertices();
        assertEquals(BlockoutMesh.vertexCount() * BlockoutMesh.STRIDE, vertices.remaining());
        int triangles = BlockoutMesh.vertexCount() / 3;
        for (int t = 0; t < triangles; t++) {
            var a = position(vertices, 3 * t);
            var b = position(vertices, 3 * t + 1);
            var c = position(vertices, 3 * t + 2);
            var normal = normal(vertices, 3 * t);
            var winding = b.minus(a).cross(c.minus(a)).normalized();
            assertEquals(1, winding.dot(normal), 1e-5, "triangle " + t + " is counter-clockwise from outside");
        }
    }

    @Test
    void theTableHoldsThePilesAndTheRailsFrameTheSurface() {
        var boxes = BlockoutMesh.boxes();
        var table = boxes.getFirst();
        assertTrue(table.max().x() > BoardLayout.PILE_X + 0.5f, "under the piles");
        assertTrue(table.max().z() > BoardLayout.HAND_Z, "under the hand");
        assertTrue(table.max().y() < 0, "below the play surface");
        for (var rail : boxes.subList(1, boxes.size())) {
            boolean outside = rail.min().x() >= BoardLayout.HALF_WIDTH - 1e-4 || rail.max().x() <= -BoardLayout.HALF_WIDTH + 1e-4
                    || rail.min().z() >= BoardLayout.HALF_DEPTH - 1e-4 || rail.max().z() <= -BoardLayout.HALF_DEPTH + 1e-4;
            assertTrue(outside, "a rail leaves the surface clear: " + rail);
            assertTrue(rail.max().y() < BoardLayout.HAND_Y, "the hand passes over it");
        }
        assertEquals(5, boxes.size());
    }

    private static Vec3 position(ByteBuffer vertices, int vertex) {
        int at = vertex * BlockoutMesh.STRIDE;
        return new Vec3(vertices.getFloat(at), vertices.getFloat(at + 4), vertices.getFloat(at + 8));
    }

    private static Vec3 normal(ByteBuffer vertices, int vertex) {
        int at = vertex * BlockoutMesh.STRIDE + 12;
        return new Vec3(vertices.getFloat(at), vertices.getFloat(at + 4), vertices.getFloat(at + 8));
    }
}
