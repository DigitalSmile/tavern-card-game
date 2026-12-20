package io.github.digitalsmile.tavern.faces.geom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RectTest {

    @Test
    void edgesContainmentAndOverlap() {
        var r = new Rect(10, 20, 30, 40);
        assertEquals(40, r.right());
        assertEquals(60, r.bottom());
        assertTrue(r.contains(new Rect(10, 20, 30, 40)));
        assertTrue(r.contains(new Rect(15, 25, 5, 5)));
        assertFalse(r.contains(new Rect(15, 25, 30, 5)));
        assertTrue(r.intersects(new Rect(39, 59, 5, 5)));
        assertFalse(r.intersects(new Rect(40, 20, 5, 5)), "touching edges share no pixel");
        assertEquals(new Rect(8, 18, 34, 44), r.grow(2));
    }

    @Test
    void emptyAndNegative() {
        assertTrue(new Rect(0, 0, 0, 5).isEmpty());
        assertFalse(new Rect(0, 0, 1, 1).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new Rect(0, 0, -1, 1));
    }
}
