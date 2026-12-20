package io.github.digitalsmile.tavern.render.card;

import io.github.digitalsmile.tavern.render.math.Mat4;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardMarksTest {

    @Test
    void powerAndToneShareAFloatAsDoArmorAndShield() {
        var marks = new CardMarks(7, CardMarks.Tone.DAMAGED, 3, true);
        assertEquals(2007f, marks.packedPower());
        assertEquals(1003f, marks.packedArmor());
        assertEquals(-1f, CardMarks.PLAIN.packedPower(), "no power on the face");
        assertEquals(0f, CardMarks.PLAIN.packedArmor());
        assertEquals(CardMarks.Tone.BOOSTED, CardMarks.Tone.of(2));
        assertEquals(CardMarks.Tone.BASE, CardMarks.Tone.of(0));
        assertThrows(IllegalArgumentException.class, () -> new CardMarks(-2, CardMarks.Tone.BASE, 0, false));
        assertThrows(IllegalArgumentException.class, () -> new CardMarks(1, CardMarks.Tone.BASE, 1000, false));
    }

    @Test
    void theStatusesBitsRideOnTheArmorsThousands() {
        var marks = new CardMarks(3, CardMarks.Tone.BASE, 2, Set.of(CardStatus.LOCK, CardStatus.POISON));
        assertEquals(2 + 1000f * (CardStatus.LOCK.bit() | CardStatus.POISON.bit()), marks.packedArmor());
        assertFalse(marks.shield());
        assertTrue(new CardMarks(3, CardMarks.Tone.BASE, 0, Set.of(CardStatus.SHIELD)).shield());
        assertEquals(new CardMarks(3, CardMarks.Tone.BASE, 0, true), new CardMarks(3, CardMarks.Tone.BASE, 0,
                Set.of(CardStatus.SHIELD)), "the Shield alone, as before");
        var all = new CardMarks(20, CardMarks.Tone.BASE, 20, EnumSet.allOf(CardStatus.class));
        assertEquals(20 + 1000f * 127, all.packedArmor(), "every status, exact in a float");
    }

    @Test
    void theMarksGoIntoTheInstancesLastFloats() {
        var look = new CardLook(0x102030, false, 1).marks(new CardMarks(5, CardMarks.Tone.BOOSTED, 0, false));
        var packed = CardInstance.pack(List.of(new CardInstance(Mat4.identity(),
                look, 0, 0)));
        packed.position(88);
        assertEquals(1005f, packed.getFloat());
        assertEquals(0f, packed.getFloat());
    }
}
