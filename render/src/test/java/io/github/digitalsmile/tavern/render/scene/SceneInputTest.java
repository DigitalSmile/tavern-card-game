package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneInputTest {

    @Test
    void settersSayWhetherAnythingChanged() {
        var input = new SceneInput();
        assertTrue(input.hover(OptionalInt.of(1)));
        assertFalse(input.hover(OptionalInt.of(1)));
        assertTrue(input.marked(Set.of(1, 2)));
        assertFalse(input.marked(Set.of(2, 1)));
        assertTrue(input.gap(Optional.of(new Gap(Lane.PLAYER_MELEE, 0))));
        assertFalse(input.gap(Optional.of(new Gap(Lane.PLAYER_MELEE, 0))));
        assertTrue(input.markedPiles(Set.of(Pile.PLAYER_DECK)));
        assertFalse(input.markedPiles(Set.of(Pile.PLAYER_DECK)));
        assertTrue(input.hoverPile(Optional.of(Pile.PLAYER_DECK)));
        assertFalse(input.hoverPile(Optional.of(Pile.PLAYER_DECK)));
        assertFalse(input.drop(), "nothing dragged");
        assertFalse(input.clearSelection(), "nothing selected");
        input.toggleSelected(3);
        assertEquals(OptionalInt.of(3), input.selected());
        assertTrue(input.clearSelection());
        input.toggleSelected(3);
        input.toggleSelected(3);
        assertTrue(input.selected().isEmpty(), "toggled off");
    }

    @Test
    void aDragFloatsOverItsPointUntilDropped() {
        var input = new SceneInput();
        var point = new Vec3(1, 0, 2);
        input.drag(4, point);
        assertEquals(OptionalInt.of(4), input.dragged());
        assertEquals(point, input.dragPoint());
        assertTrue(input.drop());
        assertTrue(input.dragged().isEmpty());
    }

    @Test
    void retainingLetsGoOfGoneCardsButKeepsTheMarks() {
        var input = new SceneInput();
        input.hover(OptionalInt.of(1));
        input.toggleSelected(2);
        input.drag(3, Vec3.ZERO);
        input.marked(Set.of(1, 2, 3));
        input.retain(Set.of(2));
        assertTrue(input.hovered().isEmpty());
        assertEquals(OptionalInt.of(2), input.selected());
        assertTrue(input.dragged().isEmpty());
        assertEquals(Set.of(1, 2, 3), input.marked());
    }
}
