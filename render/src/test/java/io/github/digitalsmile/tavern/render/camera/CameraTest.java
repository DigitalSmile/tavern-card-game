package io.github.digitalsmile.tavern.render.camera;

import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraTest {

    private static final Camera CAMERA =
            Camera.pitched(new Vec3(0, 0, 0.5f), Math.toRadians(63), 10, Math.toRadians(38), 1, 40);

    @Test
    void pitchedSitsAboveThePlayerSide() {
        var eye = CAMERA.eye();
        assertEquals(10 * Math.sin(Math.toRadians(63)), eye.y(), 1e-4);
        assertEquals(0.5 + 10 * Math.cos(Math.toRadians(63)), eye.z(), 1e-4);
    }

    @Test
    void theTargetIsInTheMiddleOfTheScreen() {
        var screen = CAMERA.screen(CAMERA.target(), 16 / 9.0);
        assertEquals(0.5, screen.x(), 1e-5);
        assertEquals(0.5, screen.y(), 1e-5);
        assertTrue(screen.z() > 0 && screen.z() < 1);
    }

    @Test
    void theMiddleRayGoesThroughTheTarget() {
        var ray = CAMERA.ray(0.5, 0.5, 16 / 9.0);
        var toTarget = CAMERA.target().minus(ray.origin());
        assertTrue(ray.direction().near(toTarget.normalized(), 1e-4f));
    }

    @Test
    void theNearerSideIsLowerOnTheScreen() {
        var near = CAMERA.screen(new Vec3(0, 0, 2), 1.5);
        var far = CAMERA.screen(new Vec3(0, 0, -2), 1.5);
        assertTrue(near.y() > far.y(), "the player's side is at the bottom");
    }

    @ParameterizedTest
    @CsvSource({"0.1, 0.2", "0.9, 0.85", "0.5, 0.05", "0.3, 0.7"})
    void aRayThroughAPointsScreenPositionPassesThroughThePoint(double fx, double fy) {
        var aspect = 16 / 10.0;
        var ray = CAMERA.ray(fx, fy, aspect);
        // Where the ray meets the board plane, projected back, is where it started.
        var t = -ray.origin().y() / ray.direction().y();
        var onBoard = ray.at(t);
        var screen = CAMERA.screen(onBoard, aspect);
        assertEquals(fx, screen.x(), 1e-4);
        assertEquals(fy, screen.y(), 1e-4);
    }

    @Test
    void refusesABadLens() {
        assertThrows(IllegalArgumentException.class,
                () -> new Camera(Vec3.UP, Vec3.ZERO, Vec3.UP, 0, 1, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new Camera(Vec3.UP, Vec3.ZERO, Vec3.UP, 1, 10, 1));
    }

    @Test
    void aViewNarrowerThanItsFitAspectKeepsItsWidthAndShowsMoreHeight() {
        var target = new Vec3(0, 0, 0.5f);
        var fitted = Camera.pitched(target, Math.toRadians(63), 10, Math.toRadians(38), 1, 40, 16 / 9.0);
        var plain = Camera.pitched(target, Math.toRadians(63), 10, Math.toRadians(38), 1, 40);
        assertEquals(Math.toRadians(38), fitted.fovY(16 / 9.0), 1e-12, "as is at its aspect");
        assertEquals(Math.toRadians(38), fitted.fovY(21 / 9.0), 1e-12, "and wider");
        assertTrue(fitted.fovY(16 / 10.0) > Math.toRadians(38), "wider below it");
        var edge = new Vec3(4, 0, 0.5f);
        assertEquals(fitted.screen(edge, 16 / 9.0).x(), fitted.screen(edge, 16 / 10.0).x(), 1e-5,
                "a point at the side stays where it was across the width");
        assertTrue(plain.screen(edge, 16 / 10.0).x() > fitted.screen(edge, 16 / 10.0).x(), "where it would leave it");
        var moved = fitted.moved(new Vec3(1, 0, 0));
        assertEquals(16 / 9.0, moved.fitAspect());
        assertEquals(new Vec3(1, 0, 0.5f), moved.target());
    }
}
