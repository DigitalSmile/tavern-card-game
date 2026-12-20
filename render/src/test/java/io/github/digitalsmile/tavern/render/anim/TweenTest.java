package io.github.digitalsmile.tavern.render.anim;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.motion.Easing;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TweenTest {

    private static final CardPose FROM = CardPose.of(Vec3.ZERO, 0);
    private static final CardPose TO = CardPose.of(new Vec3(10, 0, 0), 0);

    @Test
    void itWaitsTravelsAndArrives() {
        var tween = new Tween(FROM, 1, 2, Easing.LINEAR, 0);
        assertEquals(FROM, tween.at(0.5, TO), "before the start");
        assertEquals(5, tween.at(2, TO).position().x(), 1e-6);
        assertEquals(TO, tween.at(3, TO));
        assertFalse(tween.done(2.99));
        assertTrue(tween.done(3));
        assertEquals(3, tween.end());
    }

    @Test
    void theEndFollowsAMovingTarget() {
        var tween = new Tween(FROM, 0, 1, Easing.LINEAR, 0);
        var moved = CardPose.of(new Vec3(20, 0, 0), 0);
        assertEquals(10, tween.at(0.5, moved).position().x(), 1e-6);
    }

    @Test
    void itLasts() {
        assertThrows(IllegalArgumentException.class, () -> new Tween(FROM, 0, 0, Easing.LINEAR, 0));
    }
}
