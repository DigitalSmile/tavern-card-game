package io.github.digitalsmile.gwent.render.board;

import io.github.digitalsmile.gwent.render.anim.CardPose;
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

    public static final float HAND_Z = 3.00f;
    public static final float HAND_Y = 0.30f;
    public static final double HAND_TILT = Math.toRadians(15);
    /// How much larger than a row card a hand card is: at rest it looks a row card's size on the
    /// screen, as the design system has it, being nearer the camera (ADR 0079; ADR 0055 had made it
    /// 1.3); [#HAND_ZOOM] on hover.
    public static final float HAND_SCALE = 0.85f;
    /// Centre to centre of two hand cards while they fit side by side, and the width a full hand
    /// overlaps into.
    public static final float HAND_PITCH = 0.74f * HAND_SCALE;
    public static final float HAND_WIDTH = 7.75f;

    /// A little nearer than the far edge allows (ADR 0090): lying over the rail, a hair higher, it keeps in view.
    public static final float OPPONENT_HAND_Z = -2.80f;
    public static final float OPPONENT_HAND_PITCH = 0.42f;
    /// The piles' distance from the centre line: beside the hands (design system 2.2), on the boards'
    /// side strips, |x| 4.05 to 4.92 (board-art.md 2), so they lie on the plank (ADR 0121); as far out
    /// as the narrow near edge of a 16:10 view lets the player's whole deck show.
    public static final float PILE_X = 4.40f;
    /// The player's piles' z: a little in from the hand, where the view is wider, as far from the
    /// centre line as the opponent's.
    public static final float PILE_Z = -OPPONENT_HAND_Z;
    /// The width of the board frame's rails, around the play surface, and the height of their tops.
    public static final float FRAME_RAIL = 0.22f;
    public static final float FRAME_RAIL_TOP = 0.09f;
    /// The right column of signs (ADR 0066): its x, just outside the frame's right rail, and the z of
    /// each side's medallion and crowns, the coin on the centre line. The medallions stand level
    /// between each side's two rows.
    public static final float SIGNS_X = HALF_WIDTH + FRAME_RAIL + 0.5f;
    public static final float MEDALLION_Z = (MELEE_Z + RANGED_Z) / 2;
    public static final float CROWNS_Z = 0.62f;
    /// Half the table the board lies on: past the screen's edges at 16:9, so the right column of
    /// signs stands on it (ADR 0056).
    public static final float TABLE_HALF_WIDTH = 7.0f;
    /// How many cards one layer of a pile stands for, how many layers a pile shows at most, and how
    /// far apart its layers lie (ADR 0046).
    public static final int CARDS_PER_LAYER = 2;
    public static final int MAX_LAYERS = 12;
    public static final float LAYER_STEP = CardMesh.THICKNESS + 0.002f;
    /// The leader slots' x: left of the rows, level with each side's ranged row (design system 2.2,
    /// "Player leader area"; ADR 0046).
    public static final float LEADER_X = -(ROW_HALF_WIDTH + 0.95f);
    /// Where a row's total is shown: past the right end of the row, on the frame's rail (design system
    /// 2.2, "Row tiles"; ADR 0046), where no card of the row covers it (ADR 0121).
    public static final float ROW_TOTAL_X = HALF_WIDTH + FRAME_RAIL / 2;
    /// Where a row's emblem tile lies (ADR 0150): past the left end of the row, on the frame's left
    /// rail, across the board from its total. Nearer the rail's inner edge than the total is to its
    /// rail, so that the leader slots beside it stay clear of it on the screen too: the tile stands on
    /// the rail, above the leader cards, and the camera's perspective pushes it outwards.
    public static final float ROW_EMBLEM_X = -(HALF_WIDTH + 0.03f);

    /// A card's centre over the surface: half its thickness and a hair, so it never touches.
    public static final float REST_Y = CardMesh.THICKNESS / 2 + 0.002f;
    /// The opponent's hand's height: lying over the frame's far rail, which runs under its cards, so
    /// the rail never hides them (ADR 0090; on the table the rail covered their lower half).
    public static final float OPPONENT_HAND_Y = FRAME_RAIL_TOP + REST_Y;
    /// How far each later card of an overlapping lane is raised over the one before it.
    public static final float STACK_STEP = 0.004f;

    public static final double PITCH = Math.toRadians(63);
    public static final double FOV_Y = Math.toRadians(38);
    /// The camera's aim and distance (ADR 0065): close enough that the rows span about 19% to 81% of a
    /// 16:9 screen's width, the hand's near edge and the decks just inside its bottom.
    public static final Vec3 CAMERA_TARGET = new Vec3(0, 0, 0.75f);
    public static final double CAMERA_DISTANCE = 9.0;
    /// The aspect the layout is made for: a narrower screen sees as much of the table's width and a
    /// little more of its depth (ADR 0065).
    public static final double FIT_ASPECT = 16 / 9.0;
    public static final double NEAR = 1;
    public static final double FAR = 40;

    private static final double FACE_UP = -Math.PI / 2;
    private static final double FACE_DOWN = Math.PI / 2;

    private BoardLayout() {
    }

    /// The board camera.
    public static Camera camera() {
        return Camera.pitched(CAMERA_TARGET, PITCH, CAMERA_DISTANCE, FOV_Y, NEAR, FAR, FIT_ASPECT);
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
        return cardPose(lane, index, count, lift).matrix();
    }

    /// [#pose] as a [CardPose], which the scene's tweens interpolate.
    public static CardPose cardPose(Lane lane, int index, int count, float lift) {
        var x = slotX(lane, index, count);
        var z = laneZ(lane);
        return switch (lane) {
            // Tilted towards the camera; the lift moves the card along its own normal.
            case PLAYER_HAND -> new CardPose(new Vec3(x, HAND_Y, z), FACE_UP + HAND_TILT, HAND_SCALE)
                    .lifted(lift + index * STACK_STEP);
            // Face down, so its face normal points into the surface: the lift goes straight up.
            case OPPONENT_HAND -> CardPose.of(new Vec3(x, OPPONENT_HAND_Y + index * STACK_STEP + lift, z), FACE_DOWN);
            case OPPONENT_RANGED, OPPONENT_MELEE, PLAYER_MELEE, PLAYER_RANGED ->
                    CardPose.of(new Vec3(x, REST_Y, z), FACE_UP).lifted(lift);
        };
    }

    /// How large the hovered hand card is drawn, in row cards (ADR 0053, ADR 0055). Half the design
    /// system's "Hover: 42% of screen height" at the owner's request (ADR 0082): about 23%, upright,
    /// fully visible.
    public static final float HAND_ZOOM = 1.0f;
    /// How far the zoomed hand card comes towards the camera, and rises on the screen to stay whole.
    static final float HAND_ZOOM_TOWARDS = 1.2f;
    static final float HAND_ZOOM_RISE = 0.3f;

    /// The hovered hand card's pose (ADR 0053): `base` grown to [#HAND_ZOOM], turned to face
    /// `camera`, brought towards it and raised on the screen so its bottom stays in view.
    public static CardPose handZoom(CardPose base, Camera camera) {
        var towards = camera.eye().minus(base.position()).normalized();
        var forward = camera.target().minus(camera.eye()).normalized();
        var up = forward.cross(new Vec3(1, 0, 0)).normalized();
        if (up.y() < 0) {
            up = up.times(-1);
        }
        var position = base.position().plus(towards.times(HAND_ZOOM_TOWARDS)).plus(up.times(HAND_ZOOM_RISE));
        return new CardPose(position, -PITCH, HAND_ZOOM);
    }

    /// Where a pile lies: beside its side's hand, a deck face down, a graveyard face up.
    public static CardPose pile(Pile pile) {
        float x = pile.isDeck() ? PILE_X : -PILE_X;
        float z = pile.isPlayers() ? PILE_Z : OPPONENT_HAND_Z;
        return CardPose.of(new Vec3(x, REST_Y, z), pile.isDeck() ? FACE_DOWN : FACE_UP);
    }

    /// The pile lying under `point`, a point on the surface (y = 0), if any: within a card's half
    /// width and half height of the pile's centre (ADR 0058, a click on a graveyard opens it).
    public static Optional<Pile> pileAt(Vec3 point) {
        for (var pile : Pile.values()) {
            var centre = pile(pile).position();
            if (Math.abs(point.x() - centre.x()) <= CardMesh.WIDTH / 2 && Math.abs(point.z() - centre.z()) <= CardMesh.HEIGHT / 2) {
                return Optional.of(pile);
            }
        }
        return Optional.empty();
    }

    /// How many layers a pile of `count` cards shows: one per [#CARDS_PER_LAYER] cards begun, at
    /// most [#MAX_LAYERS]; none for an empty pile.
    public static int layers(int count) {
        return count <= 0 ? 0 : Math.min(MAX_LAYERS, (count + CARDS_PER_LAYER - 1) / CARDS_PER_LAYER);
    }

    /// Layer `layer` of a pile, 0 the bottom one, at [#pile].
    public static CardPose pileLayer(Pile pile, int layer) {
        var base = pile(pile);
        return new CardPose(base.position().plus(new Vec3(0, layer * LAYER_STEP, 0)), base.pitch(), base.scale());
    }

    /// Just over the top of a pile of `count` cards: where a card arriving lands and a card leaving
    /// starts from.
    public static CardPose pileTop(Pile pile, int count) {
        return pileLayer(pile, layers(count));
    }

    /// A side's leader slot, face up: the player's when `players`, else the opponent's.
    public static CardPose leader(boolean players) {
        return CardPose.of(new Vec3(LEADER_X, REST_Y, players ? RANGED_Z : -RANGED_Z), FACE_UP);
    }

    /// The point on the rail's top where `lane`'s total is shown.
    ///
    /// @throws IllegalArgumentException for a hand
    public static Vec3 rowTotal(Lane lane) {
        if (!lane.isRow()) {
            throw new IllegalArgumentException(lane + " is not a row");
        }
        return new Vec3(ROW_TOTAL_X, FRAME_RAIL_TOP, laneZ(lane));
    }

    /// The point on the left rail's top where `lane`'s emblem, its kind, is shown (ADR 0150).
    ///
    /// @throws IllegalArgumentException for a hand
    public static Vec3 rowEmblem(Lane lane) {
        var total = rowTotal(lane);
        return new Vec3(ROW_EMBLEM_X, total.y(), total.z());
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
