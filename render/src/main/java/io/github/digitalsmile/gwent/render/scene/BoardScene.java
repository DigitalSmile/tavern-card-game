package io.github.digitalsmile.gwent.render.scene;

import io.github.digitalsmile.gwent.render.anim.CardPose;
import io.github.digitalsmile.gwent.render.anim.Tween;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.camera.Camera;
import io.github.digitalsmile.gwent.render.card.CardInstance;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.pick.Picker;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.DoubleSupplier;

/// What the board shows: its cards, the hovered one and the selected one, seen through a camera.
///
/// The renderer draws [#instances()] every frame and the input layer asks [#pick] where the pointer
/// is; both run on the UI thread, which is the only thread that touches a scene.
///
/// Cards move (ADR 0044): [#cards(List, Motion)] sends every card whose place changed on its way
/// from where it is drawn now, brings new ones in from a pile or pops them in, and sends gone ones
/// to a pile as ghosts, drawn but never picked, until they arrive. Time is the scene's clock, in
/// seconds; [#cards(List)] places cards at once.
public final class BoardScene {

    /// How high a played card arcs between the hand and its slot: 0.6 card widths (design system 7).
    static final float PLAY_ARC = 0.6f * CardMesh.WIDTH;
    /// How high a card arcs to or from a pile.
    static final float PILE_ARC = 0.25f;
    /// The scale a spawned card pops in from, and a banished one shrinks to.
    static final float POP_SCALE = 0.6f;
    static final float GONE_SCALE = 0.05f;

    /// How far a hovered or selected card rises off a row, and off the hand.
    static final float HOVER_LIFT = 0.05f;
    static final float SELECTED_LIFT = 0.12f;
    static final float HAND_HOVER_LIFT = 0.12f;
    static final float HAND_SELECTED_LIFT = 0.25f;

    private final Camera camera;
    private final DoubleSupplier clock;
    private List<SceneCard> cards = List.of();
    private final Map<Integer, Tween> tweens = new HashMap<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private OptionalInt hovered = OptionalInt.empty();
    private OptionalInt selected = OptionalInt.empty();
    private Set<Integer> marked = Set.of();
    private long revision;

    /// A card gone from the scene, on its way out.
    private record Ghost(SceneCard card, Tween tween, CardPose to) {
    }

    /// A scene on the system's monotonic clock.
    public BoardScene(Camera camera) {
        this(camera, () -> System.nanoTime() / 1e9);
    }

    /// @param clock the scene's time in seconds; never going back
    public BoardScene(Camera camera, DoubleSupplier clock) {
        this.camera = Objects.requireNonNull(camera, "camera");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /// An empty scene through the board camera.
    public static BoardScene board() {
        return new BoardScene(BoardLayout.camera());
    }

    /// An empty scene through the board camera on `clock` (seconds).
    public static BoardScene board(DoubleSupplier clock) {
        return new BoardScene(BoardLayout.camera(), clock);
    }

    /// The scene's time, in seconds.
    public double now() {
        return clock.getAsDouble();
    }

    public Camera camera() {
        return camera;
    }

    public List<SceneCard> cards() {
        return cards;
    }

    /// Replaces the cards at once: no card moves, nothing is on its way any more. Hover and
    /// selection stay on keys that are still there.
    ///
    /// @throws IllegalArgumentException when two share a key, or a lane is over its capacity
    public void cards(List<SceneCard> value) {
        place(value);
        tweens.clear();
        ghosts.clear();
    }

    /// Replaces the cards and sends them on their way as `motion` says (see the class comment).
    ///
    /// @throws IllegalArgumentException when two share a key, or a lane is over its capacity
    public void cards(List<SceneCard> value, Motion motion) {
        double now = now();
        var tokens = motion.tokens();
        var shown = poses(now);
        var before = targets();
        var old = new HashMap<Integer, SceneCard>();
        cards.forEach(card -> old.put(card.key(), card));
        place(value);
        var after = targets();
        for (var card : cards) {
            int key = card.key();
            double start = now + motion.delay(key);
            var target = after.get(key);
            if (shown.containsKey(key)) {
                if (!target.equals(before.get(key))) {
                    boolean play = isHand(old.get(key).placement()) && isRow(card.placement());
                    tweens.put(key, play
                            ? new Tween(shown.get(key), start, tokens.seconds(tokens.move()), tokens.slam(), PLAY_ARC)
                            : new Tween(shown.get(key), start, tokens.seconds(tokens.move()), tokens.travel(), 0));
                }
            } else if (motion.entrances().containsKey(key)) {
                tweens.put(key, new Tween(BoardLayout.pile(motion.entrances().get(key)), start,
                        tokens.seconds(tokens.move()), tokens.arrive(), PILE_ARC));
            } else {
                tweens.put(key, new Tween(target.scaled(POP_SCALE), start, tokens.seconds(tokens.base()), tokens.pop(), 0));
            }
        }
        for (var gone : old.values()) {
            int key = gone.key();
            if (after.containsKey(key)) {
                continue;
            }
            tweens.remove(key);
            double start = now + motion.delay(key);
            var from = shown.get(key);
            var pile = motion.exits().get(key);
            ghosts.add(pile == null
                    ? new Ghost(gone, new Tween(from, start, tokens.seconds(tokens.fast()), tokens.leave(), 0), from.scaled(GONE_SCALE))
                    : new Ghost(gone, new Tween(from, start, tokens.seconds(tokens.move()), tokens.leave(), PILE_ARC),
                    BoardLayout.pile(pile)));
        }
        revision++;
    }

    /// Whether anything is on its way at the scene's time.
    public boolean animating() {
        return settledAt() > now();
    }

    /// The time at which everything on its way has arrived; any past time when nothing moves.
    public double settledAt() {
        double end = Double.NEGATIVE_INFINITY;
        for (var tween : tweens.values()) {
            end = Math.max(end, tween.end());
        }
        for (var ghost : ghosts) {
            end = Math.max(end, ghost.tween().end());
        }
        return end;
    }

    private void place(List<SceneCard> value) {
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

    /// The card under the screen position `(fx, fy)` of a view of `aspect`, or empty. Ghosts are
    /// never picked.
    public Optional<SceneCard> pick(double fx, double fy, double aspect) {
        return Picker.pick(camera.ray(fx, fy, aspect), live(now())).map(hit -> cards.get(hit.index()));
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
        var instances = live(now());
        var out = new ArrayList<ScreenAnchor>(instances.size());
        for (int i = 0; i < instances.size(); i++) {
            var screen = camera.screen(instances.get(i).model().transformPoint(local), aspect);
            out.add(new ScreenAnchor(cards.get(i).key(), screen.x(), screen.y()));
        }
        return out;
    }

    /// One instance per card, in [#cards()] order, lifted and lit by hover and selection, where it is
    /// at the scene's time; then one per ghost.
    public List<CardInstance> instances() {
        double now = now();
        var out = new ArrayList<>(live(now));
        ghosts.removeIf(ghost -> ghost.tween().done(now));
        for (var ghost : ghosts) {
            out.add(new CardInstance(ghost.tween().at(now, ghost.to()).matrix(), ghost.card().look(), 0, 0, 0));
        }
        return out;
    }

    /// The cards' instances at `now`, in [#cards()] order.
    private List<CardInstance> live(double now) {
        var targets = targets();
        var out = new ArrayList<CardInstance>(cards.size());
        for (var card : cards) {
            int key = card.key();
            var pose = targets.get(key);
            var tween = tweens.get(key);
            if (tween != null) {
                if (tween.done(now)) {
                    tweens.remove(key);
                } else {
                    pose = tween.at(now, pose);
                }
            }
            out.add(new CardInstance(pose.matrix(), card.look(), hovered.equals(OptionalInt.of(key)) ? 1 : 0,
                    selected.equals(OptionalInt.of(key)) ? 1 : 0, marked.contains(key) ? 1 : 0));
        }
        return out;
    }

    /// Where each card is drawn at `now`, by key.
    private Map<Integer, CardPose> poses(double now) {
        var targets = targets();
        var out = new HashMap<Integer, CardPose>();
        for (var card : cards) {
            var tween = tweens.get(card.key());
            var target = targets.get(card.key());
            out.put(card.key(), tween == null ? target : tween.at(now, target));
        }
        return out;
    }

    /// Where each card belongs, lifted by hover and selection, by key.
    private Map<Integer, CardPose> targets() {
        Map<Lane, Integer> counts = new EnumMap<>(Lane.class);
        for (var card : cards) {
            if (card.placement() instanceof Placement.InLane(var lane)) {
                counts.merge(lane, 1, Integer::sum);
            }
        }
        Map<Lane, Integer> next = new EnumMap<>(Lane.class);
        var out = new HashMap<Integer, CardPose>();
        for (var card : cards) {
            var isHovered = hovered.equals(OptionalInt.of(card.key()));
            var isSelected = selected.equals(OptionalInt.of(card.key()));
            out.put(card.key(), switch (card.placement()) {
                case Placement.InLane(var lane) -> {
                    var index = next.merge(lane, 1, Integer::sum) - 1;
                    yield BoardLayout.cardPose(lane, index, counts.get(lane), lift(lane, isHovered, isSelected));
                }
                case Placement.Free(var free) -> free;
            });
        }
        return out;
    }

    private static boolean isHand(Placement placement) {
        return placement instanceof Placement.InLane(var lane) && !lane.isRow();
    }

    private static boolean isRow(Placement placement) {
        return placement instanceof Placement.InLane(var lane) && lane.isRow();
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
