package io.github.digitalsmile.gwent.render.face;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NumberSheetTest {

    private static final NumberSheet.Box BOX = new NumberSheet.Box(0.1f, 0.1f, 0.2f, 0.2f);

    @Test
    void cellsFillRowsOfTheGrid() {
        var sheet = new NumberSheet(1, 2, 5, new NumberSheet.Box(0, 0, 0.2f, 0.1f), BOX, BOX, BOX,
                new NumberSheet.Box(0, 0.6f, 0.3f, 0.8f));
        assertEquals(new NumberSheet.Box(0, 0, 0.2f, 0.1f), sheet.cellOf(0));
        assertEquals(new NumberSheet.Box(0.4f, 0.1f, 0.6f, 0.2f), sheet.cellOf(7), "row 1, column 2");
        var uniforms = sheet.uniforms(3, 4);
        assertEquals(24, uniforms.length, "six float4s");
        assertEquals(3f, uniforms[0]);
        assertEquals(4f, uniforms[1]);
        assertEquals(5f, uniforms[2]);
        assertEquals(0.2f, uniforms[4]);
        assertEquals(0.6f, uniforms[21], "the icon cell's top");
        assertThrows(IllegalArgumentException.class, () -> sheet.cellOf(21));
    }

    @Test
    void twentyOneCellsMustFit() {
        assertThrows(IllegalArgumentException.class, () -> new NumberSheet(1, 2, 2, new NumberSheet.Box(0, 0, 0.5f, 0.2f),
                BOX, BOX, BOX, BOX), "2 columns x 11 rows of 0.2 do not fit");
    }
}
