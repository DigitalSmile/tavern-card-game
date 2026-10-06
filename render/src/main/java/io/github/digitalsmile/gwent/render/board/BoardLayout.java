package io.github.digitalsmile.gwent.render.board;

import io.github.digitalsmile.gwent.render.camera.Camera;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Mat4;
import io.github.digitalsmile.gwent.render.math.Vec3;

import java.util.Optional;

/// Where each lane's cards go, and the camera that sees them (plan section 6, "Scene").
///
/// World units are card heights. The play surface is the xz plane at y = 0, the player at +z. Row
/// cards lie flat, face up, their tops away from the player; the player's hand stands tilted
/// towards the camera in front of the board; the opponent's hand lies face down behind it. A lane's
/// cards are centred on it, a slot pitch apart.
///
/// The blockout of Spike A (ADR 0038): the camera keeps the plan's 63° pitch and 38° field of view;
/// fitting it to the measured layout of the original waits for the reference set.
public final class BoardLayout {

    /// Centre to centre of two neighbours on a row.
    public static final float SLOT_PITCH = 0.76f;
    /// The z of the melee rows' centres (±) and the ranged rows' centres (±).
    public static final float MELEE_Z = 0.64f;
    public static final float RANGED_Z = 1.80f;
    /// Half the play surface.
    public static final float HALF_WIDTH = 3.75f;
    public static final float HALF_DEPTH = 2.55f;
    /// A row's half depth and half width on the surface: a card and a margin. A point on the surface
    /// within them is on the row (`laneAt`).
    public static final float ROW_HALF_DEPTH = CardMesh.HEIGHT / 2 + 0.05f;
    public static final float ROW_HALF_WIDTH = 9 * SLOT_PITCH / 2 + 0.05f;

    public static final float HAND_Z = 3.10f;
    public static final float HAND_Y = 0.30f;
    public static final double HAND_TILT = Math.toRadians(15);
    public static final float HAND_PITCH = 0.74f;
    public static final float HAND_WIDTH = 7.4f;

    public static final float OPPONENT_HAND_Z = -3.05f;
    public static final float OPPONENT_HAND_PITCH = 0.42f;

    /// A card's centre over the surface: half its thickness and a hair, so it never touches.
    public static final float REST_Y = CardMesh.THICKNESS / 2 + 0.002f;
    /// How far each later card of an overlapping lane is raised over the one before it.
    public static final float STACK_STEP = 0.004f;

    public static final double PITCH = Math.toRadians(63);
    public static final double FOV_Y = Math.toRadians(38);
    public static final Vec3 CAMERA_TARGET = new Vec3(0, 0, 0.55f);
    public static final double CAMERA_DISTANCE = 10.6;
    public static final double NEAR = 1;
    public static final double FAR = 40;

    private static final double FACE_UP = -Math.PI / 2;
    private static final double FACE_DOWN = Math.PI / 2;

    private BoardLayout() {
    }

    /// The board camera.
    public static Camera camera() {
        return Camera.pitched(CAMERA_TARGET, PITCH, CAMERA_DISTANCE, FOV_Y, NEAR, FAR);
    }

    /// The z of a lane's centre line.
    public static float laneZ(Lane lane) {
        return switch (lane) {
            case OPPONENT_HAND -> OPPONENT_HAND_Z;
            case OPPONENT_RANGED -> -RANGED_Z;
            case OPPONENT_MELEE -> -MELEE_Z;
            case PLAYER_MELEE -> MELEE_Z;
            case PLAYER_RANGED -> RANGED_Z;
            case PLAYER_HAND -> HAND_Z;
        };
    }

    /// Centre to centre of two neighbours in a lane of `count` cards.
    public static float pitch(Lane lane, int count) {
        return switch (lane) {
            case PLAYER_HAND -> Math.min(HAND_PITCH, HAND_WIDTH / Math.max(1, count));
            case OPPONENT_HAND -> OPPONENT_HAND_PITCH;
            case OPPONENT_RANGED, OPPONENT_MELEE, PLAYER_MELEE, PLAYER_RANGED -> SLOT_PITCH;
        };
    }

    /// The x of card `index` of `count` in a lane: the lane's cards centred on x = 0.
    public static float slotX(Lane lane, int index, int count) {
        checkSlot(lane, index, count);
        return (index - (count - 1) / 2f) * pitch(lane, count);
    }

    /// Card `index` of `count` in `lane`, raised `lift` along its face's normal (hover, selection).
    ///
    /// @throws IllegalArgumentException when the lane holds fewer than `count` cards, or `index` is
    ///                                  not one of them
    public static Mat4 pose(Lane lane, int index, int count, float lift) {
        var x = slotX(lane, index, count);
        var z = laneZ(lane);
        return switch (lane) {
            case PLAYER_HAND -> {
                // Tilted towards the camera; the lift moves the card along its own normal.
                var tilt = FACE_UP + HAND_TILT;
                var normal = Vec3.of(0, Math.cos(HAND_TILT), Math.sin(HAND_TILT));
                var centre = new Vec3(x, HAND_Y, z).plus(normal.times(lift + index * STACK_STEP));
                yield Mat4.translation(centre).times(Mat4.rotationX(tilt));
            }
            case OPPONENT_HAND -> Mat4.translation(x, REST_Y + index * STACK_STEP + lift, z)
                    .times(Mat4.rotationX(FACE_DOWN));
            case OPPONENT_RANGED, OPPONENT_MELEE, PLAYER_MELEE, PLAYER_RANGED ->
                    Mat4.translation(x, REST_Y + lift, z).times(Mat4.rotationX(FACE_UP));
        };
    }

    /// The board row whose area holds `point`, a point on the surface (y = 0); empty off the rows,
    /// and for the hands, which are not on the surface.
    public static Optional<Lane> laneAt(Vec3 point) {
        if (Math.abs(point.x()) > ROW_HALF_WIDTH) {
            return Optional.empty();
        }
        for (var lane : Lane.values()) {
            if (lane.isRow() && Math.abs(point.z() - laneZ(lane)) <= ROW_HALF_DEPTH) {
                return Optional.of(lane);
            }
        }
        return Optional.empty();
    }

    /// Where a card dropped at `x` goes among the `count` cards of `lane`: the number of them whose
    /// centre lies left of `x`, 0 to `count`.
    public static int insertionIndex(Lane lane, float x, int count) {
        int index = 0;
        for (int i = 0; i < count; i++) {
            if (slotX(lane, i, count) < x) {
                index++;
            }
        }
        return index;
    }

    private static void checkSlot(Lane lane, int index, int count) {
        if (count < 1 || count > lane.capacity() || index < 0 || index >= count) {
            throw new IllegalArgumentException(
                    "card %d of %d in %s, which holds %d".formatted(index, count, lane, lane.capacity()));
        }
    }
}
