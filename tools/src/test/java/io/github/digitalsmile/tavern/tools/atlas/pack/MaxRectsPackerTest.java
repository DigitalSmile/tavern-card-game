package io.github.digitalsmile.tavern.tools.atlas.pack;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.tools.atlas.pack.MaxRectsPacker.Placement;
import io.github.digitalsmile.tavern.tools.atlas.pack.MaxRectsPacker.Size;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaxRectsPackerTest {

    @Test
    void fourQuartersFillOnePageExactly() {
        var placements = new MaxRectsPacker(100).pack(List.of(
                new Size(50, 50), new Size(50, 50), new Size(50, 50), new Size(50, 50)));
        assertTrue(placements.stream().allMatch(p -> p.page() == 0));
        assertDisjointInside(placements, 100, 100);
    }

    @Test
    void opensAPageWhenNoneFits() {
        var placements = new MaxRectsPacker(100).pack(List.of(new Size(80, 80), new Size(80, 80), new Size(20, 20)));
        assertEquals(0, placements.get(0).page());
        assertEquals(1, placements.get(1).page());
        assertEquals(0, placements.get(2).page(), "a small item still goes into the first page's free space");
        assertDisjointInside(placements, 100, 100);
    }

    @Test
    void manyRandomItemsNeverOverlapAndRepeat() {
        var random = new Random(7);
        var sizes = new ArrayList<Size>();
        for (int i = 0; i < 300; i++) {
            sizes.add(new Size(1 + random.nextInt(120), 1 + random.nextInt(120)));
        }
        var packer = new MaxRectsPacker(256, 512);
        var placements = packer.pack(sizes);
        for (int i = 0; i < sizes.size(); i++) {
            assertEquals(sizes.get(i).width(), placements.get(i).rect().width());
            assertEquals(sizes.get(i).height(), placements.get(i).rect().height());
        }
        assertDisjointInside(placements, 256, 512);
        assertEquals(placements, packer.pack(sizes), "same input, same layout");
    }

    @Test
    void rejectsItemsLargerThanAPage() {
        var packer = new MaxRectsPacker(64, 32);
        assertThrows(IllegalArgumentException.class, () -> packer.pack(List.of(new Size(10, 33))));
        assertThrows(IllegalArgumentException.class, () -> new MaxRectsPacker(0));
    }

    private static void assertDisjointInside(List<Placement> placements, int width, int height) {
        var page = new Rect(0, 0, width, height);
        for (int i = 0; i < placements.size(); i++) {
            var a = placements.get(i);
            assertTrue(page.contains(a.rect()), a + " is inside the page");
            for (int j = i + 1; j < placements.size(); j++) {
                var b = placements.get(j);
                assertFalse(a.page() == b.page() && a.rect().intersects(b.rect()), a + " overlaps " + b);
            }
        }
    }
}
