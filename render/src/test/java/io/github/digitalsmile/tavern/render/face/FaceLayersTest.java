package io.github.digitalsmile.tavern.render.face;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaceLayersTest {

    @Test
    void facesTakeFreeLayersFirst() {
        var layers = new FaceLayers(3);
        assertEquals(OptionalInt.of(0), layers.admit(10, 1));
        assertEquals(OptionalInt.of(1), layers.admit(11, 1));
        assertEquals(OptionalInt.of(0), layers.admit(10, 2), "a resident face keeps its layer");
        assertEquals(OptionalInt.of(1), layers.find(11, 2));
        assertEquals(2, layers.resident());
        assertTrue(layers.find(12, 2).isEmpty());
    }

    @Test
    void aFullArrayGivesUpTheFaceDrawnLongestAgo() {
        var layers = new FaceLayers(2);
        layers.admit(10, 1);
        layers.admit(11, 2);
        layers.find(10, 3);
        assertEquals(OptionalInt.of(1), layers.admit(12, 3), "11 was drawn in frame 2, 10 in frame 3");
        assertTrue(layers.find(11, 3).isEmpty(), "11 is forgotten");
        assertEquals(2, layers.resident());
    }

    @Test
    void aLayerDrawnThisFrameIsNeverTaken() {
        var layers = new FaceLayers(1);
        layers.admit(10, 5);
        assertTrue(layers.admit(11, 5).isEmpty());
        assertEquals(OptionalInt.of(0), layers.admit(11, 6));
    }

    @Test
    void clearingForgetsEveryFace() {
        var layers = new FaceLayers(2);
        layers.admit(10, 1);
        layers.clear();
        assertEquals(0, layers.resident());
        assertTrue(layers.find(10, 2).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new FaceLayers(0));
    }
}
