package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.render.Cursor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The pointer's shape over the board (ADR 0135): a held card first, the board at work, then what a
/// press would do.
class BoardCursorTest {

    private static BoardCursor of(boolean busy, boolean holding, boolean coin, boolean row, boolean playable,
                                  boolean target) {
        return BoardCursor.of(new BoardCursor.Pointer(busy, holding, coin, row, playable, target));
    }

    @Test
    void eachPlaceHasItsShape() {
        assertEquals(BoardCursor.DEFAULT, of(false, false, false, false, false, false));
        assertEquals(BoardCursor.GRAB, of(false, false, false, false, true, false), "a playable hand card");
        assertEquals(BoardCursor.CROSSHAIR, of(false, false, false, false, false, true), "a target");
        assertEquals(BoardCursor.POINTER, of(false, false, true, false, false, false), "the coin");
        assertEquals(BoardCursor.POINTER, of(false, false, false, true, false, false), "a row that answers");
    }

    @Test
    void aHeldCardComesFirstThenTheBoardAtWork() {
        assertEquals(BoardCursor.GRABBING, of(true, true, true, true, true, true));
        assertEquals(BoardCursor.PROGRESS, of(true, false, true, false, true, true));
    }

    @Test
    void theShapesAreGoldberrysAndTheClassesTheStylesheets() {
        assertEquals(Cursor.GRABBING, BoardCursor.GRABBING.shape());
        assertEquals("cursor-crosshair", BoardCursor.CROSSHAIR.className());
    }
}
