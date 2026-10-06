package io.github.digitalsmile.gwent.app.card.face;

import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.rules.card.Faction;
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
            for (var language : Language.values()) {
                var front = FaceKey.front(202148, style, language);
                assertEquals(front, FaceKey.of(front.code()));
                assertNotEquals(0, front.code());
                codes.add(front.code());
            }
            for (var faction : Faction.values()) {
                var back = FaceKey.back(faction, style);
                assertEquals(back, FaceKey.of(back.code()));
                assertEquals(faction, back.faction());
                codes.add(back.code());
            }
        }
        assertEquals(2 * 2 + 2 * Faction.values().length, codes.size(), "no two keys share a code");
    }

    @Test
    void aFrontHasNoFactionAndNoiseIsNoKey() {
        assertThrows(IllegalStateException.class, () -> FaceKey.front(1, CardStyle.SIMPLE, Language.ENGLISH).faction());
        assertThrows(IllegalArgumentException.class, () -> FaceKey.of(0));
        assertThrows(IllegalArgumentException.class, () -> FaceKey.of(12345));
        assertThrows(IllegalArgumentException.class, () -> FaceKey.front(-1, CardStyle.SIMPLE, Language.ENGLISH));
    }

    @Test
    void stylesParse() {
        assertEquals(CardStyle.SIMPLE, CardStyle.parse("Simple"));
        assertEquals(CardStyle.ARTWORK, CardStyle.parse("art"));
        assertEquals("artwork", CardStyle.ARTWORK.word());
        assertThrows(IllegalArgumentException.class, () -> CardStyle.parse("fancy"));
    }
}
