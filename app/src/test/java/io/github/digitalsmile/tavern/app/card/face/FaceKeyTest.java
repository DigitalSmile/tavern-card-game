package io.github.digitalsmile.tavern.app.card.face;

import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FaceKeyTest {

    @Test
    void everyKeyPacksIntoANonZeroCodeAndBack() {
        var codes = new HashSet<Long>();
        for (var style : CardStyle.values()) {
            var front = FaceKey.front(202148, style);
            assertEquals(front, FaceKey.of(front.code()));
            assertNotEquals(0, front.code());
            codes.add(front.code());
            for (var faction : Faction.values()) {
                var back = FaceKey.back(faction, style);
                assertEquals(back, FaceKey.of(back.code()));
                assertEquals(faction, back.faction());
                codes.add(back.code());
            }
        }
        for (var sheet : new FaceKey[]{FaceKey.powerDigits(), FaceKey.armorDigits(), FaceKey.armorIcon(),
                FaceKey.scoreDigits()}) {
            assertEquals(sheet, FaceKey.of(sheet.code()));
            codes.add(sheet.code());
        }
        var overlay = FaceKey.overlay(202148);
        assertEquals(overlay, FaceKey.of(overlay.code()));
        codes.add(overlay.code());
        assertEquals(2 + 2 * Faction.values().length + 4 + 1, codes.size(), "no two keys share a code");
    }

    @Test
    void aFrontHasNoFactionAndNoiseIsNoKey() {
        assertThrows(IllegalStateException.class, () -> FaceKey.front(1, CardStyle.SIMPLE).faction());
        assertThrows(IllegalArgumentException.class, () -> FaceKey.of(0));
        assertThrows(IllegalArgumentException.class, () -> FaceKey.of(12345));
        assertThrows(IllegalArgumentException.class, () -> FaceKey.front(-1, CardStyle.SIMPLE));
    }

    @Test
    void stylesParse() {
        assertEquals(CardStyle.SIMPLE, CardStyle.parse("Simple"));
        assertEquals(CardStyle.ARTWORK, CardStyle.parse("art"));
        assertEquals("artwork", CardStyle.ARTWORK.word());
        assertThrows(IllegalArgumentException.class, () -> CardStyle.parse("fancy"));
    }
}
