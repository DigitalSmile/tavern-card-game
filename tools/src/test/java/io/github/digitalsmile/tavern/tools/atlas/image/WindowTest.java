package io.github.digitalsmile.tavern.tools.atlas.image;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WindowTest {

    @Test
    void fourPartsAroundAnInnerWindow() {
        assertEquals(List.of(
                        new Rect(0, 0, 10, 2),
                        new Rect(0, 8, 10, 4),
                        new Rect(0, 2, 3, 6),
                        new Rect(7, 2, 3, 6)),
                Window.around(new Rect(0, 0, 10, 12), new Rect(3, 2, 4, 6)));
    }

    @Test
    void aWindowOnTheEdgeLeavesOutEmptyParts() {
        assertEquals(List.of(new Rect(0, 5, 10, 5)), Window.around(new Rect(0, 0, 10, 10), new Rect(0, 0, 10, 5)));
        assertThrows(IllegalArgumentException.class, () -> Window.around(new Rect(0, 0, 4, 4), new Rect(2, 2, 4, 4)));
    }
}
