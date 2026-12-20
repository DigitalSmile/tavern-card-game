package io.github.digitalsmile.tavern.tools.palette.color;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LabTest {

    @Test
    void whiteBlackAndThePrimaries() {
        assertLab(100, 0, 0, Lab.of(0xFFFFFF));
        assertLab(0, 0, 0, Lab.of(0x000000));
        assertLab(53.24, 80.09, 67.20, Lab.of(0xFF0000));
        assertLab(87.73, -86.18, 83.18, Lab.of(0x00FF00));
        assertLab(32.30, 79.19, -107.86, Lab.of(0x0000FF));
    }

    @Test
    void middleGreyIsNeutral() {
        var grey = Lab.of(0x777777);
        assertEquals(50.03, grey.l(), 0.05);
        assertEquals(0, grey.a(), 0.01);
        assertEquals(0, grey.b(), 0.01);
    }

    @Test
    void decodesTheSrgbCurve() {
        assertEquals(0, Lab.linear(0), 1e-12);
        assertEquals(1, Lab.linear(255), 1e-12);
        assertEquals(10 / 255.0 / 12.92, Lab.linear(10), 1e-12, "the linear toe");
        assertEquals(0.2158605, Lab.linear(128), 1e-6);
    }

    private static void assertLab(double l, double a, double b, Lab lab) {
        assertEquals(l, lab.l(), 0.05, "L");
        assertEquals(a, lab.a(), 0.05, "a");
        assertEquals(b, lab.b(), 0.05, "b");
    }
}
