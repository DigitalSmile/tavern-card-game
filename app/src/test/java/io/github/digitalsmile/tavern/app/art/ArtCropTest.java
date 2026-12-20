package io.github.digitalsmile.tavern.app.art;

import dev.goldberry.render.model.PhysicalRect;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The parts of a card's art the menus show (ADR 0189).
class ArtCropTest {

    @Test
    void aCropIsCutOutOfTheArtInItsPixels() {
        assertEquals(new PhysicalRect(0, 285, 992, 313), ArtCrop.STRIP.in(992, 1424));
        assertEquals(new PhysicalRect(0, 0, 992, 1168), ArtCrop.TILE.in(992, 1424));
        assertEquals(new PhysicalRect(0, 0, 1, 1), new ArtCrop(0, 0, 1, 1, 10, 10).in(1, 1));
    }

    @Test
    void aCropLiesInsideTheArtAndIsScaledToASize() {
        assertThrows(IllegalArgumentException.class, () -> new ArtCrop(0.5, 0, 0.6, 1, 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new ArtCrop(0, 0, 0, 1, 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new ArtCrop(0, 0, 1, 1, 0, 10));
    }

    @Test
    void everyCropHasItsOwnKey() {
        assertEquals(3, Set.of(ArtCrop.STRIP.key(), ArtCrop.BANNER.key(), ArtCrop.TILE.key()).size());
    }
}
