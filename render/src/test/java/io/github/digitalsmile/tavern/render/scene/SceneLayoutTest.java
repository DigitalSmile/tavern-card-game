package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneLayoutTest {

    private static final CardLook LOOK = new CardLook(0x4060A0, false, 1);
    private static final List<SceneCard> ROW = List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK),
            new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK));

    @Test
    void cardsLieInTheirLanesSlots() {
        var targets = SceneLayout.targets(ROW, new SceneInput(), OptionalInt.empty(), BoardLayout.camera());
        assertEquals(BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 2, 0), targets.get(1));
        assertEquals(BoardLayout.cardPose(Lane.PLAYER_MELEE, 1, 2, 0), targets.get(2));
    }

    @Test
    void aGapOpensASlotAndTheCardsAfterItMoveOn() {
        var input = new SceneInput();
        input.gap(Optional.of(new Gap(Lane.PLAYER_MELEE, 1)));
        var targets = SceneLayout.targets(ROW, input, OptionalInt.empty(), BoardLayout.camera());
        assertEquals(BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 3, 0), targets.get(1));
        assertEquals(BoardLayout.cardPose(Lane.PLAYER_MELEE, 2, 3, 0), targets.get(2));
    }

    @Test
    void aDraggedCardFloatsOverItsPointAndItsLaneClosesUp() {
        var input = new SceneInput();
        var point = new Vec3(1, 0, 1);
        input.drag(1, point);
        var targets = SceneLayout.targets(ROW, input, OptionalInt.empty(), BoardLayout.camera());
        assertTrue(targets.get(1).position().near(point.plus(new Vec3(0, SceneLayout.DRAG_HEIGHT, 0)), 1e-6f));
        assertEquals(BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0), targets.get(2));
    }

    @Test
    void theHoveredRowCardIsLiftedAndZoomedAsAskedNotAsTheInputSays() {
        var input = new SceneInput();
        input.hover(OptionalInt.of(2));
        var asked = SceneLayout.targets(ROW, input, OptionalInt.of(1), BoardLayout.camera());
        assertEquals(BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 2, SceneLayout.HOVER_LIFT).scaled(SceneLayout.BOARD_ZOOM),
                asked.get(1));
        assertEquals(BoardLayout.cardPose(Lane.PLAYER_MELEE, 1, 2, 0), asked.get(2));
    }
}
