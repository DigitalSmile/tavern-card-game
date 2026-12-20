package io.github.digitalsmile.tavern.render.pick;

import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Ray;
import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PickerTest {

    private static final CardLook LOOK = new CardLook(0x808080, false, 0);
    private static final Mat4 FACE_UP = Mat4.rotationX(-Math.PI / 2);

    private static CardInstance flatAt(float x, float y, float z) {
        return new CardInstance(Mat4.translation(x, y, z).times(FACE_UP), LOOK, 0, 0);
    }

    private static Ray down(float x, float z) {
        return new Ray(new Vec3(x, 10, z), new Vec3(0, -1, 0));
    }

    @Test
    void aRayDownOntoACardHitsIt() {
        var hit = Picker.pick(down(0.2f, -0.3f), List.of(flatAt(0, 0, 0))).orElseThrow();
        assertEquals(0, hit.index());
        assertEquals(10, hit.distance(), 1e-4);
    }

    @Test
    void aRayBesideACardMisses() {
        var cards = List.of(flatAt(0, 0, 0));
        assertTrue(Picker.pick(down(CardMesh.WIDTH / 2 + 0.01f, 0), cards).isEmpty());
        assertTrue(Picker.pick(down(0, CardMesh.HEIGHT / 2 + 0.01f), cards).isEmpty());
    }

    @Test
    void theRoundedCornerIsNotTheCard() {
        var cards = List.of(flatAt(0, 0, 0));
        var x = CardMesh.WIDTH / 2 - 0.002f;
        var z = CardMesh.HEIGHT / 2 - 0.002f;
        assertTrue(Picker.pick(down(x, z), cards).isEmpty());
        assertTrue(Picker.pick(down(x, 0), cards).isPresent());
    }

    @Test
    void theNearestOfTwoOverlappingCardsWins() {
        var cards = List.of(flatAt(0, 0, 0), flatAt(0.3f, 0.01f, 0));
        assertEquals(1, Picker.pick(down(0.1f, 0), cards).orElseThrow().index());
        assertEquals(0, Picker.pick(down(-0.2f, 0), cards).orElseThrow().index());
    }

    @Test
    void aCardBehindTheRayOrAlongItIsMissed() {
        var below = List.of(flatAt(0, 0, 0));
        assertTrue(Picker.pick(new Ray(new Vec3(0, 1, 0), Vec3.UP), below).isEmpty());
        assertTrue(Picker.pick(new Ray(new Vec3(-5, 0, 0), new Vec3(1, 0, 0)), below).isEmpty());
    }

    @Test
    void distancesAreInWorldUnitsForScaledCards() {
        var big = new CardInstance(FACE_UP.times(Mat4.scaling(3)), LOOK, 0, 0);
        var small = flatAt(0, 0.5f, 0);
        var hit = Picker.pick(down(0, 0), List.of(big, small)).orElseThrow();
        assertEquals(1, hit.index(), "the card above wins, though the big one is nearer in its own units");
        assertEquals(9.5, hit.distance(), 1e-4);
    }
}
