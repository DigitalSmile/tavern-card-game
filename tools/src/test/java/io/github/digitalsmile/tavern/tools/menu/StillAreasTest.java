package io.github.digitalsmile.tavern.tools.menu;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// What looks like fire and is not (ADR 0131): the war camp's sun stays still.
class StillAreasTest {

    @Test
    void theWarCampsSunIsStillAndTheOthersHaveNothing() {
        var sun = StillAreas.of("war-camp-at-dusk");
        assertEquals(1, sun.size());
        assertTrue(sun.getFirst().contains(0.721, 0.357), "the sun's middle");
        assertFalse(sun.getFirst().contains(0.88, 0.69), "the lantern on the table");
        assertTrue(StillAreas.of("tavern-at-night").isEmpty());
    }

    @Test
    void anAreaIsABoxInsideThePicture() {
        assertThrows(IllegalArgumentException.class, () -> new StillAreas.Area(0.5, 0.2, 0.4, 0.3));
        assertThrows(IllegalArgumentException.class, () -> new StillAreas.Area(0.1, 0.2, 1.2, 0.3));
    }

    @Test
    void aFlameInAStillAreaLeavesTheMaskEmpty() {
        int width = 100;
        int height = 50;
        var picture = new int[width * height];
        Arrays.fill(picture, 0xFF141018);
        for (int y = 20; y < 30; y++) {
            for (int x = 70; x < 80; x++) {
                picture[y * width + x] = 0xFFFFD070;
            }
        }
        var moving = BackdropMask.of(picture, width, height);
        var still = BackdropMask.of(picture, width, height, List.of(new StillAreas.Area(0.6, 0.3, 0.9, 0.7)));
        assertTrue((moving[25 * width + 75] >>> 16 & 0xFF) > 200, "a flame elsewhere");
        assertTrue(Arrays.stream(still).allMatch(argb -> argb == 0xFF000000), "no flame, no light");
    }
}
