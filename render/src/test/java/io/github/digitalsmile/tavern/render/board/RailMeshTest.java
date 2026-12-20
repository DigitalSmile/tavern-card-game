package io.github.digitalsmile.tavern.render.board;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RailMeshTest {

    @Test
    void everyTriangleFacesItsNormal() {
        var vertices = RailMesh.vertices();
        assertEquals(RailMesh.vertexCount() * RailMesh.STRIDE, vertices.remaining());
        for (int t = 0; t < RailMesh.vertexCount() / 3; t++) {
            var a = vector(vertices, 3 * t, 0);
            var b = vector(vertices, 3 * t + 1, 0);
            var c = vector(vertices, 3 * t + 2, 0);
            var winding = b.minus(a).cross(c.minus(a)).normalized();
            assertEquals(1, winding.dot(vector(vertices, 3 * t, 12)), 1e-5, "triangle " + t + " is counter-clockwise from outside");
        }
    }

    @Test
    void theSurfaceFrameIsOrthonormalAndTheUvFollowsIt() {
        var vertices = RailMesh.vertices();
        for (int v = 0; v < RailMesh.vertexCount(); v++) {
            var position = vector(vertices, v, 0);
            var normal = vector(vertices, v, 12);
            var tangent = vector(vertices, v, 24);
            var bitangent = vector(vertices, v, 36);
            assertEquals(0, normal.dot(tangent), 1e-6, "vertex " + v);
            assertEquals(0, normal.dot(bitangent), 1e-6, "vertex " + v);
            assertEquals(0, tangent.dot(bitangent), 1e-6, "vertex " + v);
            int at = v * RailMesh.STRIDE + 48;
            assertEquals(position.dot(tangent), vertices.getFloat(at), 1e-6, "u in world units along the tangent");
            assertEquals(position.dot(bitangent), vertices.getFloat(at + 4), 1e-6, "v in world units along the bitangent");
        }
    }

    @Test
    void theTopRunsAlongTheRailAndTheSidesDown() {
        var vertices = RailMesh.vertices();
        for (int v = 0; v < RailMesh.vertexCount(); v++) {
            var box = (v < RailMesh.HALF_VERTICES ? RailMesh.boxes(true) : RailMesh.boxes(false))
                    .get(v % RailMesh.HALF_VERTICES / RailMesh.BOX_VERTICES);
            var normal = vector(vertices, v, 12);
            var tangent = vector(vertices, v, 24);
            var bitangent = vector(vertices, v, 36);
            if (normal.y() > 0.5f) {
                assertEquals(1, Math.abs(box.alongX() ? tangent.x() : tangent.z()), 1e-6, "the top's u runs along " + box);
            } else {
                assertEquals(-1, bitangent.y(), 1e-6, "a side's v runs down");
            }
        }
    }

    @Test
    void eachHalfFramesItsOwnSideOfTheCentreLine() {
        assertEquals(3, RailMesh.boxes(true).size());
        assertEquals(3, RailMesh.boxes(false).size());
        for (var box : RailMesh.boxes(true)) {
            assertTrue(box.min().z() >= 0, "near: " + box);
        }
        for (var box : RailMesh.boxes(false)) {
            assertTrue(box.max().z() <= 0, "far: " + box);
        }
        // The blockout's rails, cut at the centre line: the same footprint.
        float area = 0;
        for (var near : new boolean[]{true, false}) {
            for (var box : RailMesh.boxes(near)) {
                area += (box.max().x() - box.min().x()) * (box.max().z() - box.min().z());
            }
        }
        float blockout = 0;
        for (var box : BlockoutMesh.boxes().subList(1, BlockoutMesh.boxes().size())) {
            blockout += (box.max().x() - box.min().x()) * (box.max().z() - box.min().z());
            assertEquals(BoardLayout.FRAME_RAIL_TOP, box.max().y(), 1e-6);
        }
        assertEquals(blockout, area, 1e-4);
    }

    private static Vec3 vector(ByteBuffer vertices, int vertex, int offset) {
        int at = vertex * RailMesh.STRIDE + offset;
        return new Vec3(vertices.getFloat(at), vertices.getFloat(at + 4), vertices.getFloat(at + 8));
    }
}
