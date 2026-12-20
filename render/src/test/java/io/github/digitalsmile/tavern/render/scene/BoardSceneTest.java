package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.pick.Picker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardSceneTest {

    /// A clock that never moves, so no test depends on how long the machine takes (ADR 0209).
    private static final DoubleSupplier STILL = () -> 0;

    private static final CardLook LOOK = new CardLook(0x4060A0, false, 1);

    private static List<SceneCard> fullBoard() {
        var cards = new ArrayList<SceneCard>();
        var key = 0;
        for (var lane : Lane.values()) {
            for (var i = 0; i < lane.capacity(); i++) {
                cards.add(new SceneCard(key++, Placement.in(lane), LOOK));
            }
        }
        return cards;
    }

    @Test
    void refusesDuplicateKeysAndOverfullLanes() {
        var scene = BoardScene.board(STILL);
        var twice = new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK);
        assertThrows(IllegalArgumentException.class, () -> scene.cards(List.of(twice, twice)));
        var ten = new ArrayList<SceneCard>();
        for (var i = 0; i < 10; i++) {
            ten.add(new SceneCard(i, Placement.in(Lane.PLAYER_MELEE), LOOK));
        }
        assertThrows(IllegalArgumentException.class, () -> scene.cards(ten));
    }

    @Test
    void markedCardsCarryTheMarkAndUnknownKeysAreIgnored() {
        var scene = BoardScene.board(STILL);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        long before = scene.revision();
        scene.marked(Set.of(2, 99));
        assertTrue(scene.revision() > before);
        assertEquals(0f, scene.instances().get(0).mark());
        assertEquals(1f, scene.instances().get(1).mark());
        long after = scene.revision();
        scene.marked(Set.of(99, 2));
        assertEquals(after, scene.revision(), "the same marks change nothing");
    }

    @Test
    void theSurfaceUnderTheScreenCentreIsTheCameraTarget() {
        var scene = BoardScene.board(STILL);
        var target = scene.camera().screen(BoardLayout.CAMERA_TARGET, 16 / 9.0);
        var point = scene.surface(target.x(), target.y(), 16 / 9.0).orElseThrow();
        assertTrue(point.near(BoardLayout.CAMERA_TARGET, 1e-3f), point.toString());
        assertEquals(0, point.y(), 1e-4);
        assertTrue(scene.surface(0.5, -20, 16 / 9.0).isEmpty(), "far above the view, the ray looks up");
    }

    @Test
    void anchorsAreWhereTheCardPointsLandOnScreen() {
        var scene = BoardScene.board(STILL);
        scene.cards(List.of(new SceneCard(7, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        var anchors = scene.anchors(Vec3.ZERO, 16 / 9.0);
        assertEquals(1, anchors.size());
        assertEquals(7, anchors.getFirst().key());
        var picked = scene.pick(anchors.getFirst().fx(), anchors.getFirst().fy(), 16 / 9.0).orElseThrow();
        assertEquals(7, picked.key(), "the centre's anchor picks the card");
    }

    @Test
    void instancesFollowTheCardsInOrder() {
        var scene = BoardScene.board(STILL);
        var free = CardPose.of(new Vec3(9, 9, 9), 0);
        scene.cards(List.of(new SceneCard(5, Placement.at(free), LOOK),
                new SceneCard(6, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        var instances = scene.instances();
        assertEquals(2, instances.size());
        assertEquals(free.matrix(), instances.get(0).model());
        assertEquals(0, instances.get(1).model().transformPoint(Vec3.ZERO).x(), 1e-6);
    }

    /// The round trip the input layer relies on: the screen position of any card's centre picks
    /// that card.
    @ParameterizedTest
    @ValueSource(doubles = {16 / 9.0, 16 / 10.0})
    void everyCardIsPickedAtItsOwnCentre(double aspect) {
        var scene = BoardScene.board(STILL);
        scene.cards(fullBoard());
        var instances = scene.instances();
        for (var i = 0; i < instances.size(); i++) {
            var centre = instances.get(i).model().transformPoint(Vec3.ZERO);
            var screen = scene.camera().screen(centre, aspect);
            var picked = scene.pick(screen.x(), screen.y(), aspect).orElseThrow();
            assertEquals(scene.cards().get(i).key(), picked.key(), "card " + i);
        }
    }

    @Test
    void theSurfaceBetweenRowsPicksNothing() {
        var scene = BoardScene.board(STILL);
        scene.cards(fullBoard());
        var screen = scene.camera().screen(Vec3.ZERO, 16 / 9.0);
        assertTrue(scene.pick(screen.x(), screen.y(), 16 / 9.0).isEmpty());
    }

    @Test
    void hoverAndSelectionLiftTheCardOnItsSpring() {
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        var resting = scene.instances().getFirst().model().transformPoint(Vec3.ZERO).y();
        var revision = scene.revision();
        assertTrue(scene.hover(OptionalInt.of(1)));
        assertFalse(scene.hover(OptionalInt.of(1)), "unchanged");
        assertTrue(scene.revision() > revision);
        assertEquals(resting, scene.instances().getFirst().model().transformPoint(Vec3.ZERO).y(), 1e-6, "not yet");
        assertTrue(scene.animating(), "the spring is on its way");
        now[0] = 2;
        var hovered = scene.instances().getFirst();
        assertEquals(resting + SceneLayout.HOVER_LIFT, hovered.model().transformPoint(Vec3.ZERO).y(), 1e-4);
        assertEquals(1, hovered.hover());
        assertFalse(scene.animating(), "at rest");
        scene.toggleSelected(1);
        now[0] = 4;
        var selected = scene.instances().getFirst();
        assertEquals(resting + SceneLayout.SELECTED_LIFT, selected.model().transformPoint(Vec3.ZERO).y(), 1e-4);
        assertEquals(1, selected.selected());
        scene.toggleSelected(1);
        assertTrue(scene.selected().isEmpty());
    }

    @Test
    void replacingTheCardsKeepsHoverOnlyOnCardsStillThere() {
        var scene = BoardScene.board(STILL);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_HAND), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_HAND), LOOK)));
        scene.hover(OptionalInt.of(1));
        scene.toggleSelected(2);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        assertEquals(OptionalInt.of(1), scene.hovered());
        assertTrue(scene.selected().isEmpty());
        scene.clearSelection();
        assertTrue(scene.selected().isEmpty());
    }

    @Test
    void theHandIsPickedByItsSlotsAtRestWhateverTheZoomCovers() {
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        var hand = new ArrayList<SceneCard>();
        for (int key = 1; key <= 6; key++) {
            hand.add(new SceneCard(key, Placement.in(Lane.PLAYER_HAND), LOOK));
        }
        scene.cards(hand);
        // Each card's slot centre at rest, before anything is hovered.
        var slots = new ArrayList<Vec3>();
        for (var instance : scene.instances()) {
            slots.add(scene.camera().screen(instance.model().transformPoint(Vec3.ZERO), 16 / 9.0));
        }
        scene.hover(OptionalInt.of(3));
        for (int step = 1; step <= 60; step++) {
            now[0] = step / 60.0;
            scene.instances();
        }
        for (int index = 0; index < slots.size(); index++) {
            var slot = slots.get(index);
            assertEquals(index + 1, scene.pick(slot.x(), slot.y(), 16 / 9.0).orElseThrow().key(),
                    "slot " + index + " picks its own card, the zoomed card 3 over it or not");
        }
        var zoomed = scene.instances().get(2).model();
        var top = scene.camera().screen(zoomed.transformPoint(new Vec3(0, CardMesh.HEIGHT * 0.4f, 0)), 16 / 9.0);
        assertEquals(3, scene.pick(top.x(), top.y(), 16 / 9.0).orElseThrow().key(),
                "above the slots, the zoomed card keeps the hover");
    }

    /// The height on the screen of the scene's third card, on a row.
    private static double rowHeight(BoardScene scene) {
        var m = scene.instances().get(2).model();
        var t = scene.camera().screen(m.transformPoint(new Vec3(0, CardMesh.HEIGHT / 2, 0)), 16 / 9.0);
        var b = scene.camera().screen(m.transformPoint(new Vec3(0, -CardMesh.HEIGHT / 2, 0)), 16 / 9.0);
        return b.y() - t.y();
    }

    @Test
    void theHoveredHandCardKeepsTheHoverWhereItsZoomCoversANeighboursSlot() {
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        var hand = new ArrayList<SceneCard>();
        for (int key = 1; key <= 10; key++) {
            hand.add(new SceneCard(key, Placement.in(Lane.PLAYER_HAND), LOOK));
        }
        scene.cards(hand);
        var restingNeighbour = scene.instances().get(5).model();
        scene.hover(OptionalInt.of(5));
        for (int step = 1; step <= 60; step++) {
            now[0] = step / 60.0;
            scene.instances();
        }
        var zoomed = scene.instances().get(4).model();
        // Points across the zoomed card's lower half, from its centre to its right edge: some lie on
        // the right neighbour's slot at rest.
        int onNeighbourSlot = 0;
        for (int i = 0; i <= 10; i++) {
            var local = new Vec3(CardMesh.WIDTH / 2 * 0.95f * i / 10, -CardMesh.HEIGHT * 0.25f, 0);
            var at = scene.camera().screen(zoomed.transformPoint(local), 16 / 9.0);
            if (overSlot(scene, restingNeighbour, at)) {
                onNeighbourSlot++;
            }
            assertEquals(5, scene.pick(at.x(), at.y(), 16 / 9.0).orElseThrow().key(), "on the zoomed card, step " + i);
        }
        assertTrue(onNeighbourSlot > 0, "the zoom reaches over the neighbour's slot, as the case needs");
        var beyond = scene.camera().screen(restingNeighbour.transformPoint(new Vec3(CardMesh.WIDTH * 0.3f, 0, 0)), 16 / 9.0);
        assertEquals(6, scene.pick(beyond.x(), beyond.y(), 16 / 9.0).orElseThrow().key(), "off it, the neighbour");
    }

    @Test
    void pickingBetweenFramesLeavesTheCardsWhereTheyAre() {
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        var hand = new ArrayList<SceneCard>();
        for (int key = 1; key <= 5; key++) {
            hand.add(new SceneCard(key, Placement.in(Lane.PLAYER_HAND), LOOK));
        }
        scene.cards(hand);
        scene.hover(OptionalInt.of(3));
        for (int step = 1; step <= 90; step++) {
            now[0] = step / 60.0;
            scene.instances();
        }
        var zoomed = scene.instances().get(2).model();
        var at = scene.camera().screen(zoomed.transformPoint(Vec3.ZERO), 16 / 9.0);
        // A pointer move with the hover cleared for a moment, as SceneInput does (ADR 0084), many
        // times between two frames: none of it may pull the zoomed card back (ADR 0085).
        for (int move = 1; move <= 8; move++) {
            now[0] += 0.002;
            scene.hover(OptionalInt.empty());
            assertEquals(3, scene.pick(at.x(), at.y(), 16 / 9.0, OptionalInt.of(3)).orElseThrow().key());
            scene.hover(OptionalInt.of(3));
        }
        assertTrue(scene.instances().get(2).model().near(zoomed, 1e-4f), "still zoomed");
    }

    /// Whether the screen point `at` falls on the card drawn with `model`.
    private static boolean overSlot(BoardScene scene, Mat4 model, Vec3 at) {
        var ray = scene.camera().ray(at.x(), at.y(), 16 / 9.0);
        return Picker.pick(ray, List.of(new CardInstance(model, LOOK, 0, 0))).isPresent();
    }

    @Test
    void aHoveredHandCardZoomsToFaceTheCameraAndARowCardGrows() {
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_HAND), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_HAND), LOOK),
                new SceneCard(3, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        var before = scene.camera().screen(scene.instances().get(0).model().transformPoint(Vec3.ZERO), 16 / 9.0);
        scene.hover(OptionalInt.of(1));
        for (int step = 1; step <= 120; step++) {
            now[0] = step / 60.0;
            scene.instances();
        }
        var zoomed = scene.instances().get(0).model();
        float scale = zoomed.transformDirection(new Vec3(1, 0, 0)).length();
        assertEquals(BoardLayout.HAND_ZOOM, scale, 0.02, "a row card's size, nearer the eye");
        var top = scene.camera().screen(zoomed.transformPoint(new Vec3(0, CardMesh.HEIGHT / 2, 0)), 16 / 9.0);
        var bottom = scene.camera().screen(zoomed.transformPoint(new Vec3(0, -CardMesh.HEIGHT / 2, 0)), 16 / 9.0);
        assertTrue(bottom.y() < 1 && top.y() > 0, "the whole card on the screen: " + top + " to " + bottom);
        var centre = scene.camera().screen(zoomed.transformPoint(Vec3.ZERO), 16 / 9.0);
        assertTrue(centre.y() < before.y(), "raised");
        double high = bottom.y() - top.y();
        assertTrue(high > 0.2 && high < 0.25, "a fifth to a quarter of the screen high (ADR 0082): " + high);
        assertTrue(high > 1.4 * rowHeight(scene), "well larger than a row card on the screen");
        scene.hover(OptionalInt.of(3));
        for (int step = 121; step <= 240; step++) {
            now[0] = step / 60.0;
            scene.instances();
        }
        assertEquals(SceneLayout.BOARD_ZOOM, scene.instances().get(2).model().transformDirection(new Vec3(1, 0, 0)).length(),
                0.02);
        assertEquals(BoardLayout.HAND_SCALE, scene.instances().get(0).model().transformDirection(new Vec3(1, 0, 0)).length(),
                0.02, "back to its size when the pointer leaves");
        assertFalse(scene.animating());
    }

    @Test
    void aMarkedGraveyardsTopLayerWearsTheRimAndUnderThePointerIsLitAndLifted() {
        var scene = BoardScene.board(STILL);
        scene.piles(Map.of(Pile.PLAYER_DECK, new PileStack(10, LOOK), Pile.PLAYER_GRAVEYARD, new PileStack(6, LOOK)));
        int layers = BoardLayout.layers(6);
        var graveyard = scene.instances().subList(BoardLayout.layers(10), BoardLayout.layers(10) + layers);
        assertTrue(graveyard.stream().allMatch(layer -> layer.mark() == 0 && layer.hover() == 0), "plain at first");
        scene.markedPiles(Set.of(Pile.PLAYER_GRAVEYARD));
        assertTrue(scene.hoverPile(Optional.of(Pile.PLAYER_GRAVEYARD)));
        assertFalse(scene.hoverPile(Optional.of(Pile.PLAYER_GRAVEYARD)), "no change");
        var lit = scene.instances().subList(BoardLayout.layers(10), BoardLayout.layers(10) + layers);
        var top = lit.getLast();
        assertEquals(1, top.mark(), 1e-9, "the rim a card a click acts on wears (ADR 0163)");
        assertEquals(1, top.hover(), 1e-9, "lit under the pointer");
        var rest = BoardLayout.pileLayer(Pile.PLAYER_GRAVEYARD, layers - 1).position();
        assertEquals(rest.y() + SceneLayout.HOVER_LIFT, top.model().transformPoint(Vec3.ZERO).y(), 1e-5, "and lifted");
        assertTrue(lit.subList(0, layers - 1).stream().allMatch(layer -> layer.mark() == 0 && layer.hover() == 0),
                "the layers under it stay plain");
        assertTrue(scene.instances().subList(0, BoardLayout.layers(10)).stream().allMatch(layer -> layer.mark() == 0),
                "the deck is not marked");
    }
}
