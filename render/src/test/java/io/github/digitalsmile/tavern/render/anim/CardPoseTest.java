package io.github.digitalsmile.tavern.render.anim;

import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardPoseTest {

    private static final double FACE_UP = -Math.PI / 2;
    private static final double FACE_DOWN = Math.PI / 2;

    @Test
    void theMatrixIsTranslationThenPitchThenScale() {
        var pose = new CardPose(new Vec3(1, 2, 3), FACE_UP, 2);
        var expected = Mat4.translation(1, 2, 3).times(Mat4.rotationX(FACE_UP)).times(Mat4.scaling(2));
        assertTrue(expected.near(pose.matrix(), 1e-6f));
        assertTrue(Mat4.translation(1, 2, 3).times(Mat4.rotationX(FACE_UP)).near(CardPose.of(new Vec3(1, 2, 3), FACE_UP).matrix(), 1e-6f));
    }

    @Test
    void aFlipTurnsThroughTheAngle() {
        var down = CardPose.of(Vec3.ZERO, FACE_DOWN);
        var up = CardPose.of(new Vec3(0, 0, 2), FACE_UP);
        var half = CardPose.lerp(down, up, 0.5, 0);
        assertEquals(0, half.pitch(), 1e-9, "upright half way: the card turns over, it does not collapse");
        assertEquals(1, half.scale());
        assertTrue(half.position().near(new Vec3(0, 0, 1), 1e-6f));
    }

    @Test
    void theArcPeaksHalfWayAndVanishesAtTheEnds() {
        var a = CardPose.of(Vec3.ZERO, FACE_UP);
        var b = CardPose.of(new Vec3(4, 0, 0), FACE_UP);
        assertEquals(0.5f, CardPose.lerp(a, b, 0.5, 0.5f).position().y(), 1e-6);
        assertEquals(0f, CardPose.lerp(a, b, 1, 0.5f).position().y(), 1e-6);
        assertEquals(0f, CardPose.lerp(a, b, 0, 0.5f).position().y(), 1e-6);
    }

    @Test
    void aLiftFollowsTheFaceNormal() {
        var faceUp = CardPose.of(Vec3.ZERO, FACE_UP).lifted(0.2f);
        assertTrue(faceUp.position().near(new Vec3(0, 0.2f, 0), 1e-6f));
        assertEquals(0.5f, CardPose.of(Vec3.ZERO, 0).scaled(0.5f).scale());
    }
}
