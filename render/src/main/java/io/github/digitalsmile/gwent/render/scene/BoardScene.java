package io.github.digitalsmile.gwent.render.scene;

import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.camera.Camera;
import io.github.digitalsmile.gwent.render.card.CardInstance;
import io.github.digitalsmile.gwent.render.math.Mat4;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.pick.Picker;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/// What the board shows: its cards, the hovered one and the selected one, seen through a camera.
///
/// The renderer draws [#instances()] every frame and the input layer asks [#pick] where the pointer
/// is; both run on the UI thread, which is the only thread that touches a scene.
public final class BoardScene {

    /// How far a hovered or selected card rises off a row, and off the hand.
    static final float HOVER_LIFT = 0.05f;
    static final float SELECTED_LIFT = 0.12f;
    static final float HAND_HOVER_LIFT = 0.12f;
    static final float HAND_SELECTED_LIFT = 0.25f;

    private final Camera camera;
    private List<SceneCard> cards = List.of();
    private OptionalInt hovered = OptionalInt.empty();
    private OptionalInt selected = OptionalInt.empty();
    private Set<Integer> marked = Set.of();
    private long revision;

    public BoardScene(Camera camera) {
        this.camera = Objects.requireNonNull(camera, "camera");
    }

    /// An empty scene through the board camera.
    public static BoardScene board() {
        return new BoardScene(BoardLayout.camera());
    }

    public Camera camera() {
        return camera;
    }

    public List<SceneCard> cards() {
        return cards;
    }

    /// Replaces the cards. Hover and selection stay on keys that are still there.
    ///
    /// @throws IllegalArgumentException when two share a key, or a lane is over its capacity
    public void cards(List<SceneCard> value) {
        var keys = new HashSet<Integer>();
        var counts = new EnumMap<Lane, Integer>(Lane.class);
        for (var card : value) {
            if (!keys.add(card.key())) {
                throw new IllegalArgumentException("two cards with key " + card.key());
            }
            if (card.placement() instanceof Placement.InLane(var lane)
                    && counts.merge(lane, 1, Integer::sum) > lane.capacity()) {
                throw new IllegalArgumentException(lane + " holds " + lane.capacity() + " cards");
            }
        }
        cards = List.copyOf(value);
        hovered = keep(hovered, keys);
        selected = keep(selected, keys);
        revision++;
    }

    public OptionalInt hovered() {
        return hovered;
    }

    public OptionalInt selected() {
        return selected;
    }

    /// Sets the hovered card's key; empty for none. Returns whether it changed.
    public boolean hover(OptionalInt key) {
        if (key.equals(hovered)) {
            return false;
        }
        hovered = key;
        revision++;
        return true;
    }

    /// Selects `key`, or clears the selection when it is already selected.
    public void toggleSelected(int key) {
        selected = selected.equals(OptionalInt.of(key)) ? OptionalInt.empty() : OptionalInt.of(key);
        revision++;
    }

    public void clearSelection() {
        if (selected.isPresent()) {
            selected = OptionalInt.empty();
            revision++;
        }
    }

    /// The cards drawn with a mark rim: the ones the player can act on now. Keys not in the scene
    /// are ignored.
    public Set<Integer> marked() {
        return marked;
    }

    public void marked(Set<Integer> keys) {
        var value = Set.copyOf(keys);
        if (!value.equals(marked)) {
            marked = value;
            revision++;
        }
    }

    /// Goes up with every change: a renderer drawing on demand redraws when it moves.
    public long revision() {
        return revision;
    }

    /// The card under the screen position `(fx, fy)` of a view of `aspect`, or empty.
    public Optional<SceneCard> pick(double fx, double fy, double aspect) {
        return Picker.pick(camera.ray(fx, fy, aspect), instances()).map(hit -> cards.get(hit.index()));
    }

    /// Where the screen position `(fx, fy)` of a view of `aspect` meets the play surface (y = 0), or
    /// empty when it looks above the horizon.
    public Optional<Vec3> surface(double fx, double fy, double aspect) {
        var ray = camera.ray(fx, fy, aspect);
        if (ray.direction().y() >= 0) {
            return Optional.empty();
        }
        return Optional.of(ray.at(-ray.origin().y() / ray.direction().y()));
    }

    /// Where `local`, a point in card space (the mesh's: x across, y up the face, z out of it), lands
    /// on the screen for every card, in [#cards()] order.
    public List<ScreenAnchor> anchors(Vec3 local, double aspect) {
        var instances = instances();
        var out = new ArrayList<ScreenAnchor>(instances.size());
        for (int i = 0; i < instances.size(); i++) {
            var screen = camera.screen(instances.get(i).model().transformPoint(local), aspect);
            out.add(new ScreenAnchor(cards.get(i).key(), screen.x(), screen.y()));
        }
        return out;
    }

    /// One instance per card, in [#cards()] order, lifted and lit by hover and selection.
    public List<CardInstance> instances() {
        Map<Lane, Integer> counts = new EnumMap<>(Lane.class);
        for (var card : cards) {
            if (card.placement() instanceof Placement.InLane(var lane)) {
                counts.merge(lane, 1, Integer::sum);
            }
        }
        Map<Lane, Integer> next = new EnumMap<>(Lane.class);
        var out = new ArrayList<CardInstance>(cards.size());
        for (var card : cards) {
            var isHovered = hovered.equals(OptionalInt.of(card.key()));
            var isSelected = selected.equals(OptionalInt.of(card.key()));
            Mat4 pose = switch (card.placement()) {
                case Placement.InLane(var lane) -> {
                    var index = next.merge(lane, 1, Integer::sum) - 1;
                    yield BoardLayout.pose(lane, index, counts.get(lane), lift(lane, isHovered, isSelected));
                }
                case Placement.Free(var free) -> free;
            };
            out.add(new CardInstance(pose, card.look(), isHovered ? 1 : 0, isSelected ? 1 : 0,
                    marked.contains(card.key()) ? 1 : 0));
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

    private static OptionalInt keep(OptionalInt key, Set<Integer> keys) {
        return key.isPresent() && keys.contains(key.getAsInt()) ? key : OptionalInt.empty();
    }
}
