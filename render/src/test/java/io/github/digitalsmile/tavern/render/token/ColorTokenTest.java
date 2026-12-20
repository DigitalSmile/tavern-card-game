package io.github.digitalsmile.tavern.render.token;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ColorTokenTest {

    @Test
    void valuesAreUpperCaseHex() {
        var token = new ColorToken("gold-500", "gold", "#af965a", ColorSource.MEASURED, "accents", Optional.empty());
        assertEquals("#AF965A", token.value());
        assertEquals(0xAF965A, token.rgb());
        assertEquals("#00000A", ColorToken.hex(0x0A));
        assertThrows(IllegalArgumentException.class,
                () -> new ColorToken("x", "core", "AF965A", ColorSource.ESTIMATED, "", Optional.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new ColorToken("x", "core", "#AF965", ColorSource.ESTIMATED, "", Optional.empty()));
    }

    @Test
    void measuringKeepsTheNameAndRecordsTheSample() {
        var estimated = new ColorToken("frame-bronze", "card-frame", "#9A6B43", ColorSource.ESTIMATED, "border", Optional.empty());
        var measured = estimated.measured(0x8A5F3B, "shot.png 0,0,5,5");
        assertEquals("frame-bronze", measured.name());
        assertEquals("#8A5F3B", measured.value());
        assertEquals(ColorSource.MEASURED, measured.source());
        assertEquals(Optional.of("shot.png 0,0,5,5"), measured.sample());
    }

    @Test
    void sourceCodes() {
        assertEquals(ColorSource.MEASURED, ColorSource.of("M"));
        assertEquals("E", ColorSource.ESTIMATED.code());
        assertThrows(IllegalArgumentException.class, () -> ColorSource.of("X"));
    }
}
