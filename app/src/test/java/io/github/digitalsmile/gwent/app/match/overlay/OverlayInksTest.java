package io.github.digitalsmile.gwent.app.match.overlay;

import io.github.digitalsmile.gwent.app.match.view.Seat;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OverlayInksTest {

    @Test
    void theInksAreTheTokens() {
        var inks = OverlayInks.of(ColorTokens.bundled());
        assertEquals(0xFF0E5D94, inks.side(Seat.PLAYER), "side-player");
        assertEquals(0xFF870603, inks.side(Seat.OPPONENT), "side-opponent");
        assertEquals(0xFF8DE3A0, inks.turn(), "turn-active");
        assertEquals(0xFFF7D761, inks.crown());
        assertEquals(0xFFDDE7E0, inks.trailing(), "score-trailing");
        assertEquals(0xD0, inks.disc() >>> 24, "translucent");
    }

    @Test
    void fadingScalesTheAlphaOnly() {
        assertEquals(0x80123456, OverlayInks.fade(0xFF123456, 128 / 255.0));
        assertEquals(0x00123456, OverlayInks.fade(0xFF123456, -1));
        assertEquals(0x68ABCDEF, OverlayInks.fade(0xD0ABCDEF, 0.5));
    }
}
