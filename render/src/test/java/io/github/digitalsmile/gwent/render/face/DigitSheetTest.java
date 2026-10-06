package io.github.digitalsmile.gwent.render.face;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class DigitSheetTest {

    /// Digit `d` is `0.5 + d / 10` wide over its height.
    public static DigitSheet sheet() {
        var glyphs = new ArrayList<DigitSheet.Glyph>();
        for (int digit = 0; digit <= 9; digit++) {
            glyphs.add(new DigitSheet.Glyph(new NumberSheet.Box(digit / 10f, 0, (digit + 1) / 10f, 0.25f), 0.5f + digit / 10f));
        }
        return new DigitSheet(7, glyphs);
    }

    @Test
    void aNumberIsAsWideAsItsDigits() {
        var sheet = sheet();
        assertEquals(0.5f, sheet.width(0), 1e-6);
        assertEquals(0.6f + 1.4f, sheet.width(19), 1e-6);
        assertEquals(0.7f * 3, sheet.width(222), 1e-6);
        assertThrows(IllegalArgumentException.class, () -> sheet.width(-1));
    }

    @Test
    void aSheetHasTenDigits() {
        assertThrows(IllegalArgumentException.class, () -> new DigitSheet(7, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new DigitSheet.Glyph(new NumberSheet.Box(0, 0, 1, 1), 0));
    }
}
