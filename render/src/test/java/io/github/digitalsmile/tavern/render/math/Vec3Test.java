package io.github.digitalsmile.tavern.render.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Vec3Test {

    @Test
    void arithmetic() {
        var a = new Vec3(1, 2, 3);
        var b = new Vec3(4, 5, 6);
        assertEquals(new Vec3(5, 7, 9), a.plus(b));
        assertEquals(new Vec3(-3, -3, -3), a.minus(b));
        assertEquals(new Vec3(2, 4, 6), a.times(2));
        assertEquals(32, a.dot(b));
    }

    @Test
    void crossIsRightHanded() {
        assertEquals(new Vec3(0, 0, 1), new Vec3(1, 0, 0).cross(new Vec3(0, 1, 0)));
    }

    @Test
    void normalizedHasLengthOne() {
        assertEquals(1, new Vec3(3, 4, 12).normalized().length(), 1e-6f);
        assertThrows(ArithmeticException.class, Vec3.ZERO::normalized);
    }

    @Test
    void rayDirectionIsNormalized() {
        var ray = new Ray(Vec3.ZERO, new Vec3(0, 0, -5));
        assertEquals(new Vec3(0, 0, -1), ray.direction());
        assertTrue(ray.at(2).near(new Vec3(0, 0, -2), 1e-6f));
    }
}
