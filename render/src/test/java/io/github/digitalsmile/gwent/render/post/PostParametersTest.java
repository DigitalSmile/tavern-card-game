package io.github.digitalsmile.gwent.render.post;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostParametersTest {

    private static final PostParameters STANDARD = PostParameters.standard();

    @Test
    void theToneCurveLeavesEverythingBelowTheKneeAlone() {
        for (float x = 0; x <= STANDARD.toneKnee(); x += 0.05f) {
            assertEquals(x, STANDARD.tone(x), 1e-6, "at " + x);
        }
    }

    @Test
    void aboveTheKneeItBendsSmoothlyTowardsOneWithoutReachingIt() {
        float knee = STANDARD.toneKnee();
        float step = 1e-3f;
        assertEquals(1, (STANDARD.tone(knee + step) - STANDARD.tone(knee)) / step, 0.01, "the same slope at the knee");
        float previous = STANDARD.tone(knee);
        for (float x = knee + 0.05f; x < 20; x += 0.05f) {
            float y = STANDARD.tone(x);
            assertTrue(y > previous - 1e-6 && y <= 1, "rising and at most 1 at " + x + ": " + y);
            previous = y;
        }
        assertTrue(STANDARD.tone(1) > 0.9f && STANDARD.tone(1) < 1, "1 itself stays bright: " + STANDARD.tone(1));
    }

    @Test
    void aGlowBrighterThanOneKeepsItsHue() {
        // The mark rim's green at 1.8× (card.frag): its brightest channel comes to just under 1 and
        // the others keep their share of it.
        var rim = STANDARD.tone(0.55f * 1.8f, 1.8f, 0.62f * 1.8f);
        assertEquals(0.55f / 1.0f, rim[0] / rim[1], 1e-5);
        assertEquals(0.62f, rim[2] / rim[1], 1e-5);
        assertTrue(rim[1] > 0.97f && rim[1] <= 1);
        assertArrayEquals(new float[]{0.2f, 0.5f, 0.8f}, STANDARD.tone(0.2f, 0.5f, 0.8f), 1e-6f, "below the knee");
    }

    @Test
    void theUniformsAreInTheShadersOrder() {
        assertArrayEquals(new float[]{1 / 320f, 1 / 180f, 1.0f, 0.2f, 1, 0, 0, 0}, STANDARD.down(320, 180, true));
        assertArrayEquals(new float[]{1 / 40f, 1 / 22f, 1.0f, 0.2f, 0, 0, 0, 0}, STANDARD.down(40, 22, false));
        assertArrayEquals(new float[]{1 / 20f, 1 / 11f, 1.0f, 0}, STANDARD.up(20, 11));
        assertArrayEquals(new float[]{1.0f, 0.85f, 0.18f, 1.5f / 255, 16 / 9f, 2.5f, 0, 0},
                STANDARD.last(true, 16 / 9.0, 2.5), 1e-6f);
        assertEquals(0, STANDARD.last(false, 1, 0)[0], "no bloom added without it");
    }

    @Test
    void badSettingsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new PostParameters(0, 0, 1, 1, 0.8f, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PostParameters(1, 2, 1, 1, 0.8f, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PostParameters(1, 0.2f, -1, 1, 0.8f, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PostParameters(1, 0.2f, 1, 1, 1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PostParameters(1, 0.2f, 1, 1, 0.8f, 1.5f, 0));
    }
}
