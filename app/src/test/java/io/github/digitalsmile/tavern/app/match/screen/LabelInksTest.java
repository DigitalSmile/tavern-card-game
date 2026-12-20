package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LabelInksTest {

    @Test
    void inksAreTheTokensAndFollowThePowerDelta() {
        var inks = LabelInks.of(ColorTokens.bundled());
        assertEquals(0xFFFBF8D7, inks.power(0), "digit");
        assertEquals(0xFF85FE82, inks.power(3), "boost");
        assertEquals(0xFFF71412, inks.power(-1), "damage");
        assertEquals(0xFFF0DDBD, inks.armor());
        assertEquals(0xD00A0807, inks.disc(), "ink-900, translucent");
        assertEquals(0xFFC4A85B, inks.counter(), "counter");
    }
}
