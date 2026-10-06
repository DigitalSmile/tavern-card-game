package io.github.digitalsmile.gwent.app.card.face;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NameLayoutTest {

    /// Every character half the font size wide.
    private static final NameLayout.Measure HALF = (size, text) -> text.length() * size / 2;

    @Test
    void aShortNameIsOneLineAtTheLargestSize() {
        var fit = NameLayout.fit("Ciri", 100, 40, 20, 10, HALF);
        assertEquals(20, fit.size());
        assertEquals(List.of("Ciri"), fit.lines());
    }

    @Test
    void aLongerNameShrinksBeforeItWraps() {
        // 12 characters: 6 x size wide; in half steps from 20, 16.5 is the first at most 100.
        var fit = NameLayout.fit("Siege Master", 100, 40, 20, 10, HALF);
        assertEquals(List.of("Siege Master"), fit.lines());
        assertEquals(16.5, fit.size());
    }

    @Test
    void aLongNameTakesTwoLinesBrokenBetweenWords() {
        var fit = NameLayout.fit("Blue Stripes Commando", 100, 40, 20, 12, HALF);
        assertEquals(2, fit.lines().size());
        assertEquals("Blue Stripes Commando", String.join(" ", fit.lines()));
        assertTrue(fit.lines().stream().allMatch(line -> HALF.width(fit.size(), line) <= 100));
    }

    @Test
    void whatCannotFitIsCutWithAnEllipsis() {
        var fit = NameLayout.fit("Aaaaaaaaaaaa Bbbbbbbbbbbb Cccccccccccc Dddddddddddd", 60, 20, 10, 8, HALF);
        assertEquals(2, fit.lines().size());
        assertTrue(fit.lines().getLast().endsWith(NameLayout.ELLIPSIS), fit.lines().toString());
        assertTrue(fit.lines().stream().allMatch(line -> HALF.width(fit.size(), line) <= 60), fit.lines().toString());
    }

    @Test
    void wrappingKeepsAWordTooWideOnALineOfItsOwn() {
        var wide = "b".repeat(20);
        assertEquals(List.of("a", wide, "c"), NameLayout.wrap("a " + wide + " c", 20, 2, HALF));
        assertEquals("ab…", NameLayout.cut("abcdef", 3, 2, HALF));
    }
}
