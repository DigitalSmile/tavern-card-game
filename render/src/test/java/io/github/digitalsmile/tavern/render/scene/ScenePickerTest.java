package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.math.Ray;
import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Cards lying flat on the surface, face up, seen from straight above.
class ScenePickerTest {

    private static final CardLook LOOK = new CardLook(0x4060A0, false, 1);
    private static final SceneCard ONE = new SceneCard(1, Placement.in(Lane.PLAYER_HAND), LOOK);
    private static final SceneCard TWO = new SceneCard(2, Placement.in(Lane.PLAYER_HAND), LOOK);

    private static CardPose flat(float x) {
        return CardPose.of(new Vec3(x, 0, 0), -Math.PI / 2);
    }

    private static Ray down(float x) {
        return new Ray(new Vec3(x, 5, 0), new Vec3(0, -1, 0));
    }

    private static CardInstance drawn(CardPose pose) {
        return new CardInstance(pose.matrix(), LOOK, 0, 0);
    }

    @Test
    void aCardInItsSlotIsPickedByTheSlotNotWhereItIsDrawn() {
        // Card 1 rests at x = 0 but is drawn (zoomed, spread) over x = 3, where card 2 is drawn too.
        var picker = new ScenePicker(List.of(ONE, TWO), List.of(drawn(flat(3)), drawn(flat(3))),
                Map.of(1, flat(0), 2, flat(6)), card -> card.key() == 1);
        assertEquals(1, picker.pick(down(0), OptionalInt.empty()).orElseThrow().key(), "its slot");
        assertEquals(2, picker.pick(down(3), OptionalInt.empty()).orElseThrow().key(),
                "where card 1 is drawn, card 2, picked where it is drawn");
        assertTrue(picker.pick(down(6), OptionalInt.empty()).isEmpty(), "card 2's rest is not its slot");
    }

    @Test
    void theKeptCardKeepsTheHoverWhereItIsDrawn() {
        var picker = new ScenePicker(List.of(ONE, TWO), List.of(drawn(flat(3)), drawn(flat(3))),
                Map.of(1, flat(0), 2, flat(6)), card -> true);
        assertEquals(2, picker.pick(down(6), OptionalInt.empty()).orElseThrow().key(), "card 2 by its slot");
        assertEquals(1, picker.pick(down(3), OptionalInt.of(1)).orElseThrow().key(), "kept, as drawn");
        assertEquals(1, picker.pick(down(0), OptionalInt.of(1)).orElseThrow().key(), "kept, on its slot");
        assertEquals(2, picker.pick(down(6), OptionalInt.of(1)).orElseThrow().key(), "a slot the kept card is not on");
    }

    @Test
    void theSurfaceIsMetBelowTheHorizonOnly() {
        assertTrue(ScenePicker.surface(down(2)).orElseThrow().near(new Vec3(2, 0, 0), 1e-6f));
        assertTrue(ScenePicker.surface(new Ray(new Vec3(0, 5, 0), new Vec3(0, 1, 0))).isEmpty());
    }
}
