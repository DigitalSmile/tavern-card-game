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
    void theTextShrinksUntilItFitsTheRoomAndTheBoxGrowsDownFromItsTop() {
        var text = "Deploy: Damage an enemy unit by 3. If it was Spying, damage it by 5 instead.";
        var roomy = AbilityBox.fit(text, 10, 500, 320, 400, HALF);
        assertEquals(320 * AbilityBox.LARGEST, roomy.size(), 1e-9, "as large as the box allows");
        assertEquals(500, roomy.top(), 1e-9, "its top on the room's");
        var tight = AbilityBox.fit(text, 10, 500, 320, 80, HALF);
        assertTrue(tight.size() < roomy.size());
        assertTrue(tight.height() <= 80, "it fits: " + tight.height());
        for (var line : tight.lines()) {
            assertTrue(HALF.width(line, tight.size()) <= 320 - 2 * tight.pad() + 1e-9, line);
        }
        var cramped = AbilityBox.fit(text, 10, 500, 320, 10, HALF);
        assertEquals(AbilityBox.SMALLEST, cramped.size(), 1e-9, "never below the smallest size");
        assertTrue(cramped.height() > 10, "the box grows past the room rather than lose words");
    }

    @Test
    void aBoxMovesUpOnlyAsFarAsKeepsItAboveALimit() {
        var box = AbilityBox.fit("Order: draw a card.", 0, 800, 200, 400, HALF);
        assertEquals(box, box.above(2000), "already above");
        var moved = box.above(820);
        assertEquals(820, moved.top() + moved.height(), 1e-9);
        assertEquals(box.lines(), moved.lines());
    }
}
