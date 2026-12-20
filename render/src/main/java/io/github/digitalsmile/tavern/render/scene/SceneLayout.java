package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/// Where each of a scene's cards belongs, by key, given what the player is doing ([SceneInput]): in
/// its lane (closed up behind a dragged card, opened at the gap, spread around the hovered hand card),
/// lifted by hover and selection, zoomed when hovered; a dragged card over the pointer. The cards
/// follow these targets on their clips and springs ([CardMotion]).
final class SceneLayout {

    /// How far the hand's other cards move aside from the hovered one, which is zoomed (ADR 0053;
    /// halved with the zoom, ADR 0082).
    static final float HAND_SPREAD = 0.25f;
    /// How much larger a hovered card on a row or in a leader slot is drawn (ADR 0053).
    static final float BOARD_ZOOM = 1.3f;
    /// How high a dragged card floats over the point of the surface under the pointer.
    static final float DRAG_HEIGHT = 0.45f;
    /// How far a dragged card leans towards the camera from lying flat.
    static final double DRAG_TILT = Math.toRadians(25);

    /// How far a hovered or selected card rises off a row, and off the hand.
    static final float HOVER_LIFT = 0.15f;
    static final float SELECTED_LIFT = 0.12f;
    static final float HAND_HOVER_LIFT = 0.12f;
    static final float HAND_SELECTED_LIFT = 0.25f;

    private SceneLayout() {
    }

    /// Where each of `cards` belongs as if `hovered` were the hovered card (the input's own hover, or
    /// none for the hand's slots at rest, ADR 0079), the rest of `input` as it is, seen through
    /// `camera` (the hovered hand card zooms towards it).
    static Map<Integer, CardPose> targets(List<SceneCard> cards, SceneInput input, OptionalInt hovered, Camera camera) {
        var dragged = input.dragged();
        var selected = input.selected();
        Map<Lane, Integer> counts = new EnumMap<>(Lane.class);
        for (var card : cards) {
            if (card.placement() instanceof Placement.InLane(var lane) && !dragged.equals(OptionalInt.of(card.key()))) {
                counts.merge(lane, 1, Integer::sum);
            }
        }
        var open = input.gap().filter(g -> counts.getOrDefault(g.lane(), 0) < g.lane().capacity());
        open.ifPresent(g -> counts.merge(g.lane(), 1, Integer::sum));
        var indices = new HashMap<Integer, Integer>();
        Map<Lane, Integer> next = new EnumMap<>(Lane.class);
        for (var card : cards) {
            if (card.placement() instanceof Placement.InLane(var lane) && !dragged.equals(OptionalInt.of(card.key()))) {
                int index = next.merge(lane, 1, Integer::sum) - 1;
                if (open.isPresent() && open.get().lane() == lane && index >= open.get().index()) {
                    index++;
                }
                indices.put(card.key(), index);
            }
        }
        int hoveredInHand = hovered.isPresent() && dragged.isEmpty() && cards.stream().anyMatch(card -> card.key() == hovered.getAsInt()
                && card.placement().equals(Placement.in(Lane.PLAYER_HAND))) ? indices.get(hovered.getAsInt()) : -1;
        var out = new HashMap<Integer, CardPose>();
        for (var card : cards) {
            int key = card.key();
            if (dragged.equals(OptionalInt.of(key))) {
                out.put(key, CardPose.of(input.dragPoint().plus(new Vec3(0, DRAG_HEIGHT, 0)), -Math.PI / 2 + DRAG_TILT));
                continue;
            }
            var isHovered = hovered.equals(OptionalInt.of(key));
            var isSelected = selected.equals(OptionalInt.of(key));
            out.put(key, switch (card.placement()) {
                case Placement.InLane(var lane) -> {
                    int index = indices.get(key);
                    var pose = BoardLayout.cardPose(lane, index, counts.get(lane), lift(lane, isHovered, isSelected));
                    if (lane == Lane.PLAYER_HAND && hoveredInHand >= 0) {
                        if (index == hoveredInHand && !isSelected) {
                            pose = BoardLayout.handZoom(pose, camera);
                        } else if (index != hoveredInHand) {
                            float aside = index < hoveredInHand ? -HAND_SPREAD : HAND_SPREAD;
                            pose = new CardPose(pose.position().plus(new Vec3(aside, 0, 0)), pose.pitch(), pose.scale());
                        }
                    } else if (lane.isRow() && isHovered && dragged.isEmpty()) {
                        pose = pose.scaled(BOARD_ZOOM);
                    }
                    yield pose;
                }
                case Placement.Free(var free) -> isHovered && dragged.isEmpty() ? free.lifted(HOVER_LIFT).scaled(BOARD_ZOOM) : free;
            });
        }
        return out;
    }

    private static float lift(Lane lane, boolean isHovered, boolean isSelected) {
        var hand = lane == Lane.PLAYER_HAND;
        if (isSelected) {
            return hand ? HAND_SELECTED_LIFT : SELECTED_LIFT;
        }
        if (isHovered) {
            return hand ? HAND_HOVER_LIFT : HOVER_LIFT;
        }
        return 0;
    }
}
