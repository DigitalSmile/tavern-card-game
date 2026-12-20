package io.github.digitalsmile.tavern.render.motion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MotionTokensTest {

    @Test
    void theBundledTokensAreTheDesignSystemsTable() {
        var tokens = MotionTokens.bundled();
        assertEquals(80, tokens.instant());
        assertEquals(380, tokens.move());
        assertEquals(70, tokens.stagger());
        assertEquals(Easing.CUBIC_OUT, tokens.arrive());
        assertEquals(Easing.CUBIC_IN_OUT, tokens.travel());
        assertEquals(Easing.BACK_OUT, tokens.pop());
        assertEquals(Easing.SLAM, tokens.slam());
        assertEquals(1, tokens.speed());
        assertEquals(300, tokens.springStiffness());
        assertEquals(35, tokens.springDamping());
    }

    @Test
    void theSpeedSettingScalesEveryDuration() {
        var tokens = MotionTokens.bundled();
        assertEquals(0.38, tokens.seconds(tokens.move()), 1e-12);
        assertEquals(0.19, tokens.withSpeed(2).seconds(tokens.move()), 1e-12);
        assertThrows(IllegalArgumentException.class, () -> tokens.withSpeed(0));
    }
}
