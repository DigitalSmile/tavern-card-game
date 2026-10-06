package io.github.digitalsmile.gwent.render.math;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Mat4Test {

    private static final float EPSILON = 1e-5f;

    @Test
    void identityLeavesPointsAlone() {
        var p = new Vec3(1, -2, 3);
        assertEquals(p, Mat4.identity().transformPoint(p));
        assertEquals(Mat4.translation(1, 2, 3), Mat4.identity().times(Mat4.translation(1, 2, 3)));
    }

    @Test
    void translationMovesPointsNotDirections() {
        var move = Mat4.translation(1, 2, 3);
        assertEquals(new Vec3(1, 2, 3), move.transformPoint(Vec3.ZERO));
        assertEquals(new Vec3(0, 1, 0), move.transformDirection(Vec3.UP));
    }

    @Test
    void rotationsTurnCounterClockwise() {
        assertTrue(Mat4.rotationY(Math.PI / 2).transformPoint(new Vec3(1, 0, 0)).near(new Vec3(0, 0, -1), EPSILON));
        assertTrue(Mat4.rotationX(Math.PI / 2).transformPoint(new Vec3(0, 1, 0)).near(new Vec3(0, 0, 1), EPSILON));
        assertTrue(Mat4.rotationZ(Math.PI / 2).transformPoint(new Vec3(1, 0, 0)).near(new Vec3(0, 1, 0), EPSILON));
    }

    @Test
    void timesAppliesTheRightHandSideFirst() {
        var turnThenMove = Mat4.translation(5, 0, 0).times(Mat4.rotationZ(Math.PI / 2));
        assertTrue(turnThenMove.transformPoint(new Vec3(1, 0, 0)).near(new Vec3(5, 1, 0), EPSILON));
    }

    @Test
    void inverseUndoes() {
        var m = Mat4.translation(1, -2, 0.5f).times(Mat4.rotationX(0.7)).times(Mat4.rotationY(-1.1))
                .times(Mat4.scaling(2));
        assertTrue(m.times(m.inverse()).near(Mat4.identity(), 1e-4f));
        assertTrue(m.inverse().times(m).near(Mat4.identity(), 1e-4f));
        var projection = Mat4.perspective(0.8, 1.6, 0.5, 40);
        assertTrue(projection.times(projection.inverse()).near(Mat4.identity(), 1e-4f));
    }

    @Test
    void singularHasNoInverse() {
        assertThrows(ArithmeticException.class, () -> Mat4.scaling(0).inverse());
    }

    @Test
    void perspectiveMapsNearToZeroAndFarToOne() {
        var projection = Mat4.perspective(Math.toRadians(60), 1.5, 1, 10);
        assertEquals(0, projection.project(new Vec3(0, 0, -1)).z(), EPSILON);
        assertEquals(1, projection.project(new Vec3(0, 0, -10)).z(), EPSILON);
        // Up is up in clip space, and the top of the frustum is y = 1.
        var top = projection.project(new Vec3(0, (float) Math.tan(Math.toRadians(30)) * 5, -5));
        assertEquals(1, top.y(), EPSILON);
    }

    @Test
    void perspectiveRefusesNonsense() {
        assertThrows(IllegalArgumentException.class, () -> Mat4.perspective(1, 1, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> Mat4.perspective(1, 1, 5, 2));
        assertThrows(IllegalArgumentException.class, () -> Mat4.perspective(4, 1, 1, 2));
    }

    @Test
    void lookAtPutsTheEyeAtTheOriginLookingDownMinusZ() {
        var eye = new Vec3(0, 5, 5);
        var view = Mat4.lookAt(eye, Vec3.ZERO, Vec3.UP);
        assertTrue(view.transformPoint(eye).near(Vec3.ZERO, EPSILON));
        var target = view.transformPoint(Vec3.ZERO);
        assertEquals(0, target.x(), EPSILON);
        assertEquals(0, target.y(), EPSILON);
        assertEquals(-eye.length(), target.z(), EPSILON);
    }

    @Test
    void ofRowsTakesSixteen() {
        assertThrows(IllegalArgumentException.class, () -> Mat4.ofRows(1, 2, 3));
        var values = new float[16];
        values[3] = 7;
        var m = Mat4.ofRows(values);
        values[3] = 0;
        assertEquals(7, m.get(0, 3));
    }

    @Test
    void putRowsWritesRowsInOrder() {
        var out = ByteBuffer.allocate(48);
        Mat4.translation(1, 2, 3).putRows(out, 3);
        out.flip();
        float[] expected = {1, 0, 0, 1, 0, 1, 0, 2, 0, 0, 1, 3};
        for (var value : expected) {
            assertEquals(value, out.getFloat());
        }
        assertThrows(IllegalArgumentException.class, () -> Mat4.identity().putRows(ByteBuffer.allocate(80), 5));
    }

    @Test
    void anOrthographicBoxMapsOntoClipSpace() {
        var ortho = Mat4.orthographic(-2, 4, -1, 3, 1, 11);
        var near = ortho.project(Vec3.of(-2, -1, -1));
        assertEquals(-1, near.x(), 1e-6);
        assertEquals(-1, near.y(), 1e-6);
        assertEquals(0, near.z(), 1e-6, "the near plane at depth 0");
        var far = ortho.project(Vec3.of(4, 3, -11));
        assertEquals(1, far.x(), 1e-6);
        assertEquals(1, far.y(), 1e-6);
        assertEquals(1, far.z(), 1e-6, "the far plane at depth 1");
        assertThrows(IllegalArgumentException.class, () -> Mat4.orthographic(1, 1, 0, 1, 0, 1));
    }
}
