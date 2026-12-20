package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardMotionTest {

    private static final CardLook LOOK = new CardLook(0x4060A0, false, 1);
    private static final MotionTokens TOKENS = MotionTokens.bundled();
    private static final double MOVE = TOKENS.seconds(TOKENS.move());

    private static SceneCard card(int key, Lane lane) {
        return new SceneCard(key, Placement.in(lane), LOOK);
    }

    private static Map<Integer, CardPose> targets(List<SceneCard> cards) {
        return SceneLayout.targets(cards, new SceneInput(), OptionalInt.empty(), BoardLayout.camera());
    }

    @Test
    void aCardPlayedOntoARowLandsWhenItsClipEnds() {
        var motion = new CardMotion();
        var hand = List.of(card(1, Lane.PLAYER_HAND));
        var before = motion.before(hand, targets(hand), 0);
        var row = List.of(card(1, Lane.PLAYER_MELEE));
        var landings = motion.send(before, row, targets(row), Motion.of(TOKENS), 0, Map.of());
        assertEquals(1, landings.size());
        assertEquals(1, landings.getFirst().card().key());
        assertEquals(MOVE, landings.getFirst().at(), 1e-9);
        assertEquals(1 / TOKENS.speed(), landings.getFirst().scale(), 1e-9);
        assertTrue(motion.onClip(1, MOVE / 2));
        assertFalse(motion.onClip(1, MOVE));
        assertEquals(MOVE, motion.settledAt(), 1e-9);
        var landed = motion.poses(row, targets(row), MOVE, false).get(1);
        assertTrue(landed.position().near(targets(row).get(1).position(), 1e-5f), landed.toString());
    }

    @Test
    void aMoveBetweenRowsLandsNothing() {
        var motion = new CardMotion();
        var melee = List.of(card(1, Lane.PLAYER_MELEE));
        var before = motion.before(melee, targets(melee), 0);
        var ranged = List.of(card(1, Lane.PLAYER_RANGED));
        assertEquals(List.of(), motion.send(before, ranged, targets(ranged), Motion.of(TOKENS), 0, Map.of()));
        assertTrue(motion.onClip(1, 0));
    }

    @Test
    void aGoneCardLeavesForItsPileAsAGhostUntilItArrives() {
        var motion = new CardMotion();
        var row = List.of(card(1, Lane.PLAYER_MELEE));
        var before = motion.before(row, targets(row), 0);
        var exits = new Motion(TOKENS, Map.of(), Map.of(1, Pile.PLAYER_GRAVEYARD), Map.of());
        motion.send(before, List.of(), Map.of(), exits, 0, Map.of());
        assertEquals(1, motion.ghosts(MOVE / 2).size());
        var drawn = motion.drawnPoses(List.of(), Map.of(), MOVE / 2);
        assertTrue(drawn.containsKey(1), "a ghost is drawn");
        assertTrue(motion.positions(List.of(), Map.of(), 0).of(1, MOVE / 2).isPresent());
        assertEquals(List.of(), motion.ghosts(MOVE), "arrived");
    }

    @Test
    void springsRestAtTheirTargetsAndClearingStopsEverything() {
        var motion = new CardMotion();
        var row = List.of(card(1, Lane.PLAYER_MELEE));
        var targets = targets(row);
        var first = motion.poses(row, targets, 0, true).get(1);
        assertEquals(targets.get(1).position(), first.position(), "a new spring starts on its target");
        assertEquals(targets.get(1).pitch(), first.pitch(), 1e-6, "its turn too, in floats");
        assertFalse(motion.springing(targets));
        var lifted = Map.of(1, targets.get(1).lifted(SceneLayout.HOVER_LIFT));
        motion.poses(row, lifted, 0.01, true);
        assertTrue(motion.springing(lifted), "on its way to the lifted target");
        motion.clear();
        assertFalse(motion.springing(lifted));
        assertEquals(Double.NEGATIVE_INFINITY, motion.settledAt());
    }
}
