package io.github.digitalsmile.gwent.render.card;

import io.github.digitalsmile.gwent.render.math.Mat4;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
