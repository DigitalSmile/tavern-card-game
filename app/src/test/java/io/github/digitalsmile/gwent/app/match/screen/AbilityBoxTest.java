package io.github.digitalsmile.gwent.app.match.screen;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbilityBoxTest {

    /// Every character half the font size wide.
    private static final AbilityBox.Measure HALF = (text, size) -> text.length() * size / 2;

    @Test
    void wordsWrapToTheWidthAndLineBreaksStartALine() {
        assertEquals(List.of("Deploy: boost", "self by 2.", "Order: damage"),
                AbilityBox.wrap("Deploy: boost self by 2.\nOrder: damage", 14 * 5, 10, HALF));
        assertEquals(List.of("Supercalifragilistic", "ok"), AbilityBox.wrap("Supercalifragilistic ok", 30, 10, HALF),
                "a word wider than the line stands alone");
    }

    @Test
    void theTextKeepsItsSizeAndTheBoxIsAsHighAsItsLines() {
        var text = "Deploy: Damage an enemy unit by 3. If it was Spying, damage it by 5 instead.";
        var box = AbilityBox.set(text, 10, 500, 320, 20, HALF);
        assertEquals(20, box.size(), 1e-9, "set at the size asked, whatever the room (ADR 0152)");
        assertEquals(10, box.left(), 1e-9);
        assertEquals(500, box.top(), 1e-9);
        assertEquals(20 * AbilityBox.PAD, box.pad(), 1e-9, "the padding grows with the type");
        assertEquals(box.lines().size() * 20 * AbilityBox.LEADING + 2 * box.pad(), box.height(), 1e-9);
        assertTrue(box.lines().size() > 1);
        for (var line : box.lines()) {
            assertTrue(HALF.width(line, 20) <= 320 - 2 * box.pad() + 1e-9, line);
        }
        var moved = box.at(40, 60);
        assertEquals(40, moved.left(), 1e-9);
        assertEquals(60, moved.top(), 1e-9);
        assertEquals(box.lines(), moved.lines());
    }

    @Test
    void aBoxMovesUpOnlyAsFarAsKeepsItAboveALimit() {
        var box = AbilityBox.set("Order: draw a card.", 0, 800, 200, 16, HALF);
        assertEquals(box, box.above(2000), "already above");
        var moved = box.above(820);
        assertEquals(820, moved.top() + moved.height(), 1e-9);
        assertEquals(box.lines(), moved.lines());
    }
}
