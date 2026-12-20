package io.github.digitalsmile.tavern.render.face;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NumberSheetTest {

    private static final NumberSheet.Box BOX = new NumberSheet.Box(0.1f, 0.1f, 0.2f, 0.2f);

    private static final NumberSheet.Box NO_GUTTER = new NumberSheet.Box(0, 0, 0, 0);

    @Test
    void cellsFillRowsOfTheGridInsideTheirGutters() {
        var sheet = new NumberSheet(1, 2, 3, 5, new NumberSheet.Box(0, 0, 0.2f, 0.1f), new NumberSheet.Box(0, 0, 0.01f, 0.02f),
                BOX, BOX, BOX, new NumberSheet.Box(0, 0.6f, 0.3f, 0.8f));
        assertEquals(new NumberSheet.Box(0.01f, 0.02f, 0.19f, 0.08f), sheet.cellOf(0));
        var seven = sheet.cellOf(7);
        assertEquals(0.41f, seven.u0(), 1e-6, "row 1, column 2");
        assertEquals(0.12f, seven.v0(), 1e-6);
        var uniforms = sheet.uniforms(3, 4, 6);
        assertEquals(24, uniforms.length, "six float4s");
        assertEquals(List.of(3f, 4f, 5f, 6f), List.of(uniforms[0], uniforms[1], uniforms[2], uniforms[3]));
        assertEquals(0.2f, uniforms[4]);
        assertEquals(0.01f, uniforms[6], "the gutter");
        assertEquals(0.6f, uniforms[21], "the icon cell's top");
        assertThrows(IllegalArgumentException.class, () -> sheet.cellOf(21));
    }

    @Test
    void twentyOneCellsMustFitWithAnInside() {
        assertThrows(IllegalArgumentException.class, () -> new NumberSheet(1, 2, 3, 2, new NumberSheet.Box(0, 0, 0.5f, 0.2f),
                NO_GUTTER, BOX, BOX, BOX, BOX), "2 columns x 11 rows of 0.2 do not fit");
        assertThrows(IllegalArgumentException.class, () -> new NumberSheet(1, 2, 3, 5, new NumberSheet.Box(0, 0, 0.2f, 0.1f),
                new NumberSheet.Box(0, 0, 0.1f, 0.01f), BOX, BOX, BOX, BOX), "a gutter as wide as half the cell");
    }
}
