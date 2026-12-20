package io.github.digitalsmile.tavern.render.board;

import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardLayoutTest {

    @Test
    void theOpponentsHandLiesOverTheFramesRailsAndStaysOnTheScreen() {
        var camera = BoardLayout.camera();
        var rails = BlockoutMesh.boxes().subList(1, BlockoutMesh.boxes().size());
        int count = Lane.OPPONENT_HAND.capacity();
        int overRail = 0;
        for (int index = 0; index < count; index++) {
            var model = BoardLayout.pose(Lane.OPPONENT_HAND, index, count, 0);
            var corners = new ArrayList<Vec3>();
            for (float x : new float[]{-CardMesh.WIDTH / 2, CardMesh.WIDTH / 2}) {
                for (float y : new float[]{-CardMesh.HEIGHT / 2, CardMesh.HEIGHT / 2}) {
                    for (float z : new float[]{-CardMesh.THICKNESS / 2, CardMesh.THICKNESS / 2}) {
                        corners.add(model.transformPoint(new Vec3(x, y, z)));
                    }
                }
            }
            float low = (float) corners.stream().mapToDouble(Vec3::y).min().orElseThrow();
            for (var rail : rails) {
                boolean over = corners.stream().anyMatch(c -> c.x() > rail.min().x() && c.x() < rail.max().x())
                        && corners.stream().mapToDouble(Vec3::z).min().orElseThrow() < rail.max().z()
                        && corners.stream().mapToDouble(Vec3::z).max().orElseThrow() > rail.min().z();
                if (over) {
                    overRail++;
                    assertTrue(low > rail.max().y(), "card " + index + " lies over the rail, not under it: " + low);
                }
            }
            for (var corner : corners) {
                var at = camera.screen(corner, BoardLayout.FIT_ASPECT);
                assertTrue(at.y() >= 0, "card " + index + " stays on the screen: " + at);
            }
        }
        assertTrue(overRail > 0, "the far rail does run under the hand, as the case needs");
    }

    private static final Vec3 FACE = new Vec3(0, 0, 1);
    private static final Vec3 TOP = new Vec3(0, 1, 0);

    @Test
    void rowsDoNotTouch() {
        var rows = List.of(Lane.OPPONENT_RANGED, Lane.OPPONENT_MELEE, Lane.PLAYER_MELEE, Lane.PLAYER_RANGED);
        for (var i = 1; i < rows.size(); i++) {
            var gap = BoardLayout.laneZ(rows.get(i)) - BoardLayout.laneZ(rows.get(i - 1));
            assertTrue(gap > CardMesh.HEIGHT, rows.get(i - 1) + " and " + rows.get(i));
        }
    }

    @Test
    void aFullRowFitsOnTheSurfaceWithoutOverlap() {
        assertTrue(BoardLayout.SLOT_PITCH > CardMesh.WIDTH);
        var last = BoardLayout.slotX(Lane.PLAYER_MELEE, 8, 9);
        assertEquals(-last, BoardLayout.slotX(Lane.PLAYER_MELEE, 0, 9), 1e-6);
        assertTrue(last + CardMesh.WIDTH / 2 < BoardLayout.HALF_WIDTH);
        assertTrue(BoardLayout.RANGED_Z + CardMesh.HEIGHT / 2 < BoardLayout.HALF_DEPTH);
    }

    @Test
    void aLanesCardsAreCentred() {
        assertEquals(0, BoardLayout.slotX(Lane.PLAYER_RANGED, 0, 1));
        assertEquals(-BoardLayout.SLOT_PITCH / 2, BoardLayout.slotX(Lane.PLAYER_RANGED, 0, 2), 1e-6);
    }

    @ParameterizedTest
    @EnumSource(value = Lane.class, names = {"OPPONENT_RANGED", "OPPONENT_MELEE", "PLAYER_MELEE", "PLAYER_RANGED"})
    void rowCardsLieFaceUpTopAwayFromThePlayer(Lane lane) {
        var pose = BoardLayout.pose(lane, 0, 1, 0);
        assertTrue(pose.transformDirection(FACE).near(Vec3.UP, 1e-6f));
        assertTrue(pose.transformDirection(TOP).near(new Vec3(0, 0, -1), 1e-6f));
        assertEquals(BoardLayout.REST_Y, pose.transformPoint(Vec3.ZERO).y(), 1e-6);
        assertTrue(BoardLayout.REST_Y - CardMesh.THICKNESS / 2 > 0, "a card does not touch the surface");
    }

    @Test
    void theHandFacesTheCameraAndTheOpponentsHandIsFaceDown() {
        var camera = BoardLayout.camera();
        var hand = BoardLayout.pose(Lane.PLAYER_HAND, 0, 1, 0);
        var towardsEye = camera.eye().minus(hand.transformPoint(Vec3.ZERO)).normalized();
        assertTrue(hand.transformDirection(FACE).normalized().dot(towardsEye) > 0.9, "nearly square to the eye");
        var opponent = BoardLayout.pose(Lane.OPPONENT_HAND, 0, 1, 0);
        assertTrue(opponent.transformDirection(FACE).near(new Vec3(0, -1, 0), 1e-6f));
    }

    @Test
    void aLiftRaisesAlongTheFace() {
        var resting = BoardLayout.pose(Lane.PLAYER_HAND, 2, 5, 0).transformPoint(Vec3.ZERO);
        var lifted = BoardLayout.pose(Lane.PLAYER_HAND, 2, 5, 0.2f).transformPoint(Vec3.ZERO);
        var normal = BoardLayout.pose(Lane.PLAYER_HAND, 2, 5, 0).transformDirection(FACE).normalized();
        assertTrue(lifted.minus(resting).near(normal.times(0.2f), 1e-5f));
    }

    @Test
    void aPointOnAPileFindsItAndThePlayBetweenThemFindsNone() {
        for (var pile : Pile.values()) {
            var centre = BoardLayout.pile(pile).position();
            assertEquals(Optional.of(pile), BoardLayout.pileAt(new Vec3(centre.x(), 0, centre.z())), pile.toString());
            assertEquals(Optional.of(pile), BoardLayout.pileAt(new Vec3(centre.x() + CardMesh.WIDTH * 0.45f, 0,
                    centre.z() - CardMesh.HEIGHT * 0.45f)), "near its corner");
        }
        assertTrue(BoardLayout.pileAt(Vec3.ZERO).isEmpty());
        assertTrue(BoardLayout.pileAt(new Vec3(BoardLayout.PILE_X + CardMesh.WIDTH, 0, BoardLayout.HAND_Z)).isEmpty());
    }

    @Test
    void handCardsAreLargerThanRowCardsAndAFullHandStaysClearOfThePiles() {
        var hand = BoardLayout.pose(Lane.PLAYER_HAND, 0, 1, 0);
        assertEquals(BoardLayout.HAND_SCALE, hand.transformDirection(new Vec3(1, 0, 0)).length(), 1e-5);
        assertEquals(1, BoardLayout.pose(Lane.PLAYER_MELEE, 0, 1, 0).transformDirection(new Vec3(1, 0, 0)).length(), 1e-5);
        float width = CardMesh.WIDTH * BoardLayout.HAND_SCALE;
        assertTrue(BoardLayout.pitch(Lane.PLAYER_HAND, 5) >= width, "a short hand side by side");
        int full = Lane.PLAYER_HAND.capacity();
        float edge = BoardLayout.slotX(Lane.PLAYER_HAND, full - 1, full) + width / 2;
        assertTrue(edge < BoardLayout.PILE_X - CardMesh.WIDTH / 2, "a full hand ends before the deck: " + edge);
        assertTrue(BoardLayout.pitch(Lane.PLAYER_HAND, full) > 0.85f * width, "and overlaps only a little");
    }

    @Test
    void laterCardsOfAnOverlappingLaneLieHigher() {
        var first = BoardLayout.pose(Lane.OPPONENT_HAND, 0, 10, 0).transformPoint(Vec3.ZERO);
        var second = BoardLayout.pose(Lane.OPPONENT_HAND, 1, 10, 0).transformPoint(Vec3.ZERO);
        assertTrue(BoardLayout.OPPONENT_HAND_PITCH < CardMesh.WIDTH, "they overlap");
        assertTrue(second.y() > first.y());
    }

    @Test
    void refusesASlotPastTheLane() {
        assertThrows(IllegalArgumentException.class, () -> BoardLayout.pose(Lane.PLAYER_MELEE, 0, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> BoardLayout.pose(Lane.PLAYER_MELEE, 3, 3, 0));
        assertThrows(IllegalArgumentException.class, () -> BoardLayout.pose(Lane.PLAYER_MELEE, -1, 3, 0));
    }

    /// The camera sees every card of a full board, both hands included, on the usual screens, and
    /// the cards fill most of its height.
    @ParameterizedTest
    @ValueSource(doubles = {16 / 9.0, 16 / 10.0, 21 / 9.0})
    void theCameraSeesAFullBoard(double aspect) {
        var camera = BoardLayout.camera();
        var top = 1.0;
        var bottom = 0.0;
        for (var corner : fullBoardCorners()) {
            var screen = camera.screen(corner, aspect);
            assertTrue(screen.x() > 0 && screen.x() < 1 && screen.y() > 0 && screen.y() < 1,
                    corner + " is on screen at " + screen);
            top = Math.min(top, screen.y());
            bottom = Math.max(bottom, screen.y());
        }
        assertTrue(bottom - top > 0.8, "the board fills the view: " + (bottom - top));
    }

    /// The piles lie on the boards' side strips, |x| 4.05 to 4.92 (board-art.md 2; ADR 0121).
    @ParameterizedTest
    @EnumSource(Pile.class)
    void thePilesLieOnTheSideStrips(Pile pile) {
        float x = Math.abs(BoardLayout.pile(pile).position().x());
        assertTrue(x - CardMesh.WIDTH / 2 >= 4.05f - 1e-4f && x + CardMesh.WIDTH / 2 <= 4.92f, pile + " at " + x);
        assertEquals(Math.abs(BoardLayout.pile(Pile.PLAYER_DECK).position().z()),
                Math.abs(BoardLayout.pile(Pile.OPPONENT_DECK).position().z()), 1e-6, "both sides as far from the centre line");
    }

    /// The piles beside the hands are on screen, the player's whole (ADR 0065).
    @ParameterizedTest
    @ValueSource(doubles = {16 / 9.0, 16 / 10.0, 21 / 9.0})
    void theCameraSeesThePlayersPilesWhole(double aspect) {
        var camera = BoardLayout.camera();
        for (var pile : List.of(Pile.PLAYER_DECK, Pile.PLAYER_GRAVEYARD)) {
            var pose = BoardLayout.pile(pile).matrix();
            for (var x : new float[]{-CardMesh.WIDTH / 2, CardMesh.WIDTH / 2}) {
                for (var y : new float[]{-CardMesh.HEIGHT / 2, CardMesh.HEIGHT / 2}) {
                    var screen = camera.screen(pose.transformPoint(new Vec3(x, y, 0)), aspect);
                    assertTrue(screen.x() > 0 && screen.x() < 1 && screen.y() > 0 && screen.y() < 1,
                            pile + " at " + screen + " on " + aspect);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = Lane.class, names = {"OPPONENT_RANGED", "OPPONENT_MELEE", "PLAYER_MELEE", "PLAYER_RANGED"})
    void aPointOnARowIsInItsLane(Lane lane) {
        var z = BoardLayout.laneZ(lane);
        assertEquals(Optional.of(lane), BoardLayout.laneAt(new Vec3(0, 0, z)));
        assertEquals(Optional.of(lane), BoardLayout.laneAt(new Vec3(BoardLayout.ROW_HALF_WIDTH - 0.01f, 0, z + 0.4f)));
        assertEquals(Optional.empty(), BoardLayout.laneAt(new Vec3(BoardLayout.ROW_HALF_WIDTH + 0.01f, 0, z)));
    }

    @Test
    void theHandsAndTheEdgesAreInNoLane() {
        assertEquals(Optional.empty(), BoardLayout.laneAt(new Vec3(0, 0, BoardLayout.HAND_Z)));
        assertEquals(Optional.empty(), BoardLayout.laneAt(new Vec3(0, 0, BoardLayout.OPPONENT_HAND_Z)));
        assertEquals(Optional.empty(), BoardLayout.laneAt(new Vec3(0, 0, 2.45f)));
    }

    @Test
    void aDropGoesBetweenTheCardsItLandsBetween() {
        var lane = Lane.PLAYER_MELEE;
        assertEquals(0, BoardLayout.insertionIndex(lane, 0, 0), "an empty row");
        assertEquals(0, BoardLayout.insertionIndex(lane, -1, 1));
        assertEquals(1, BoardLayout.insertionIndex(lane, 1, 1));
        float between = (BoardLayout.slotX(lane, 1, 3) + BoardLayout.slotX(lane, 2, 3)) / 2;
        assertEquals(2, BoardLayout.insertionIndex(lane, between, 3));
        assertEquals(3, BoardLayout.insertionIndex(lane, 5, 3), "past the right end");
    }

    @ParameterizedTest
    @EnumSource(Pile.class)
    void thePilesLieBesideTheHandsInView(Pile pile) {
        var pose = BoardLayout.pile(pile);
        assertEquals(pile.isDeck() ? BoardLayout.PILE_X : -BoardLayout.PILE_X, pose.position().x(), 1e-6);
        var screen = BoardLayout.camera().screen(pose.position(), 16 / 9.0);
        assertTrue(screen.x() > 0 && screen.x() < 1 && screen.y() > 0 && screen.y() < 1, pile + " at " + screen);
        var normal = pose.matrix().transformDirection(FACE);
        assertEquals(pile.isDeck() ? -1 : 1, normal.y(), 1e-5, "a deck face down, a graveyard face up");
    }

    @Test
    void aPileShowsALayerPerTwoCardsUpToTwelve() {
        assertEquals(0, BoardLayout.layers(0));
        assertEquals(1, BoardLayout.layers(1));
        assertEquals(1, BoardLayout.layers(2));
        assertEquals(2, BoardLayout.layers(3));
        assertEquals(BoardLayout.MAX_LAYERS, BoardLayout.layers(25));
        var bottom = BoardLayout.pileLayer(Pile.PLAYER_DECK, 0);
        assertTrue(bottom.matrix().near(BoardLayout.pile(Pile.PLAYER_DECK).matrix(), 1e-6f));
        var top = BoardLayout.pileTop(Pile.PLAYER_DECK, 25).position();
        assertEquals(BoardLayout.REST_Y + BoardLayout.MAX_LAYERS * BoardLayout.LAYER_STEP, top.y(), 1e-6);
        assertTrue(BoardLayout.LAYER_STEP > CardMesh.THICKNESS, "layers do not touch");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theLeaderSlotsLieLeftOfTheRowsFaceUpAndInView(boolean players) {
        var pose = BoardLayout.leader(players);
        assertTrue(pose.position().x() + CardMesh.WIDTH / 2 < -BoardLayout.ROW_HALF_WIDTH, "clear of the rows");
        assertEquals(players ? BoardLayout.RANGED_Z : -BoardLayout.RANGED_Z, pose.position().z(), 1e-6);
        assertTrue(pose.matrix().transformDirection(FACE).near(Vec3.UP, 1e-6f));
        for (var corner : corners(pose.matrix())) {
            var screen = BoardLayout.camera().screen(corner, 16 / 9.0);
            assertTrue(screen.x() > 0 && screen.x() < 1 && screen.y() > 0 && screen.y() < 1, corner + " at " + screen);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Lane.class, names = {"OPPONENT_RANGED", "OPPONENT_MELEE", "PLAYER_MELEE", "PLAYER_RANGED"})
    void aRowsTotalLiesOnTheRailPastItsRightEnd(Lane lane) {
        var point = BoardLayout.rowTotal(lane);
        assertEquals(BoardLayout.laneZ(lane), point.z(), 1e-6);
        assertTrue(point.x() > BoardLayout.HALF_WIDTH && point.x() < BoardLayout.HALF_WIDTH + BoardLayout.FRAME_RAIL,
                "on the rail, clear of the row's cards (ADR 0121)");
        assertEquals(BoardLayout.FRAME_RAIL_TOP, point.y(), 1e-6);
        assertEquals(Optional.empty(), BoardLayout.laneAt(point), "a click there is not on the row");
    }

    @ParameterizedTest
    @EnumSource(value = Lane.class, names = {"OPPONENT_RANGED", "OPPONENT_MELEE", "PLAYER_MELEE", "PLAYER_RANGED"})
    void aRowsEmblemLiesOnTheLeftRailAcrossFromItsTotal(Lane lane) {
        var emblem = BoardLayout.rowEmblem(lane);
        var total = BoardLayout.rowTotal(lane);
        assertEquals(total.y(), emblem.y(), 1e-6);
        assertEquals(total.z(), emblem.z(), 1e-6);
        assertTrue(emblem.x() < -BoardLayout.HALF_WIDTH && emblem.x() > -BoardLayout.HALF_WIDTH - BoardLayout.FRAME_RAIL,
                "on the left rail");
        assertEquals(Optional.empty(), BoardLayout.laneAt(emblem), "a click there is not on the row");
    }

    @Test
    void aHandHasNoTotal() {
        assertThrows(IllegalArgumentException.class, () -> BoardLayout.rowTotal(Lane.PLAYER_HAND));
        assertThrows(IllegalArgumentException.class, () -> BoardLayout.rowEmblem(Lane.OPPONENT_HAND));
    }

    @ParameterizedTest
    @EnumSource(Lane.class)
    void theCardPoseIsThePose(Lane lane) {
        assertTrue(BoardLayout.pose(lane, 0, 2, 0.1f).near(BoardLayout.cardPose(lane, 0, 2, 0.1f).matrix(), 1e-6f));
    }

    private static List<Vec3> corners(Mat4 pose) {
        var out = new ArrayList<Vec3>();
        for (var x : new float[] {-CardMesh.WIDTH / 2, CardMesh.WIDTH / 2}) {
            for (var y : new float[] {-CardMesh.HEIGHT / 2, CardMesh.HEIGHT / 2}) {
                out.add(pose.transformPoint(new Vec3(x, y, 0)));
            }
        }
        return out;
    }

    private static List<Vec3> fullBoardCorners() {
        var corners = new ArrayList<Vec3>();
        for (var lane : Lane.values()) {
            var count = lane.capacity();
            for (var index = 0; index < count; index++) {
                Mat4 pose = BoardLayout.pose(lane, index, count, 0);
                for (var x : new float[] {-CardMesh.WIDTH / 2, CardMesh.WIDTH / 2}) {
                    for (var y : new float[] {-CardMesh.HEIGHT / 2, CardMesh.HEIGHT / 2}) {
                        corners.add(pose.transformPoint(new Vec3(x, y, 0)));
                    }
                }
            }
        }
        return corners;
    }
}
