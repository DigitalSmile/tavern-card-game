package io.github.digitalsmile.gwent.render.scene;

import io.github.digitalsmile.gwent.render.anim.CardPose;
import io.github.digitalsmile.gwent.render.anim.Spring;
import io.github.digitalsmile.gwent.render.anim.Tween;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.camera.Camera;
import io.github.digitalsmile.gwent.render.card.CardInstance;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.particle.Emission;
import io.github.digitalsmile.gwent.render.post.FocusFade;
import io.github.digitalsmile.gwent.render.particle.Emitter;
import io.github.digitalsmile.gwent.render.vfx.Anchor;
import io.github.digitalsmile.gwent.render.vfx.CameraShake;
import io.github.digitalsmile.gwent.render.vfx.CardSurface;
import io.github.digitalsmile.gwent.render.vfx.DecalMark;
import io.github.digitalsmile.gwent.render.vfx.Decals;
import io.github.digitalsmile.gwent.render.vfx.Effect;
import io.github.digitalsmile.gwent.render.vfx.EffectClass;
import io.github.digitalsmile.gwent.render.vfx.Flavor;
import io.github.digitalsmile.gwent.render.vfx.Impulses;
import io.github.digitalsmile.gwent.render.vfx.Layer;
import io.github.digitalsmile.gwent.render.vfx.PointLight;
import io.github.digitalsmile.gwent.render.vfx.PointLights;
import io.github.digitalsmile.gwent.render.vfx.Positions;
import io.github.digitalsmile.gwent.render.vfx.RibbonPath;
import io.github.digitalsmile.gwent.render.vfx.Ribbons;
import io.github.digitalsmile.gwent.render.vfx.Ripples;
import io.github.digitalsmile.gwent.render.vfx.ScreenImpulse;
import io.github.digitalsmile.gwent.render.vfx.SurfaceTracks;
import io.github.digitalsmile.gwent.render.vfx.VfxCue;
import io.github.digitalsmile.gwent.render.vfx.Wave;
import io.github.digitalsmile.gwent.render.vfx.card.CardEffects;
import io.github.digitalsmile.gwent.render.weather.RowVolume;
import io.github.digitalsmile.gwent.render.weather.Weather;
import io.github.digitalsmile.gwent.render.weather.Weathers;
import io.github.digitalsmile.gwent.render.pick.Picker;

import java.util.ArrayList;
import java.util.Comparator;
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
///
/// Between those moves every card follows its target on a spring (ADR 0045, `spring-ui`): a hover
/// lift, the hand spreading around the hovered card, a row reflowing, a gap opening for a drop, a
/// card dragged under the pointer.
///
/// Beside the hands lie the piles (ADR 0046): stacks drawn from [#piles(Map)], never picked. Cards
/// leave for and come from the top of their pile.
///
/// Bursts of particles are asked for at a time of the scene's clock ([#emit]) and taken by the
/// renderer when they are [#due] (ADR 0061). Effects are played on cards ([#play], ADR 0063): their
/// bursts follow the card, their surface tracks show on it ([#instances()]), their shakes move the
/// camera the board is drawn through ([#view()]), never the one it is picked through. A card
/// played from a hand onto a row plays the deploy impact where and when it lands. Their screen
/// impulses ([#impulse()]) and whether a panel has put the board out of focus ([#focus()]) go to the
/// post chain (ADR 0067).
///
/// Rows have weather (ADR 0069, [#weather(Map)]): its particles join the due bursts, its lights the
/// effects' lights, its frost the cards in its row, and the renderer draws its ground and volume.
public final class BoardScene {

    /// How high a played card arcs between the hand and its slot: 0.6 card widths (design system 7).
    static final float PLAY_ARC = 0.6f * CardMesh.WIDTH;
    /// How high a card arcs to or from a pile.
    static final float PILE_ARC = 0.25f;
    /// The scale a spawned card pops in from, and a banished one shrinks to.
    static final float POP_SCALE = 0.6f;
    static final float GONE_SCALE = 0.05f;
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

    private final Camera camera;
    private final DoubleSupplier clock;
    private List<SceneCard> cards = List.of();
    private final Map<Integer, Tween> tweens = new HashMap<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private final Map<Integer, Spring> springs = new HashMap<>();
    /// The pitch (x) and scale (y) of each card, on springs like its position.
    private final Map<Integer, Spring> turns = new HashMap<>();
    private MotionTokens tokens = MotionTokens.bundled();
    private CardEffects effects = CardEffects.bundled();
    private double lastStep = Double.NaN;
    private OptionalInt dragged = OptionalInt.empty();
    private Vec3 dragPoint = Vec3.ZERO;
    private Optional<Gap> gap = Optional.empty();
    private OptionalInt hovered = OptionalInt.empty();
    private OptionalInt selected = OptionalInt.empty();
    private Set<Integer> marked = Set.of();
    private Map<Pile, PileStack> piles = Map.of();
    /// The piles a click acts on, drawn with the mark rim on their top layer, and the one under the
    /// pointer, its top layer lit and lifted (ADR 0163).
    private Set<Pile> markedPiles = Set.of();
    private Optional<Pile> hoveredPile = Optional.empty();
    private final List<Scheduled> emissions = new ArrayList<>();
    private final SurfaceTracks surfaces = new SurfaceTracks();
    private final CameraShake shake = new CameraShake();
    private final PointLights lights = new PointLights();
    private final Ribbons ribbons = new Ribbons();
    private final Decals decals = new Decals();
    private final Ripples ripples = new Ripples();
    private final Impulses impulses = new Impulses();
    private final FocusFade focus = new FocusFade();
    private final Weathers weathers = new Weathers();
    private long bursts;
    private long revision;
    private long epoch;

    /// A burst asked for: at a point, or over a card (its centre, `point` above it) when it is there.
    private record Scheduled(Emitter emitter, OptionalInt key, Vec3 point, double at, long seed) {
    }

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

    /// The motion tokens the springs follow (the clips take theirs from each [Motion]).
    public void tokens(MotionTokens value) {
        tokens = Objects.requireNonNull(value, "value");
    }

    /// Lifts the card with `key` off its lane to float over `point`, a point of the surface under
    /// the pointer; its lane closes up behind it.
    public void drag(int key, Vec3 point) {
        dragged = OptionalInt.of(key);
        dragPoint = Objects.requireNonNull(point, "point");
        revision++;
    }

    /// Lets go of the dragged card: it goes back to its lane, unless the cards say otherwise.
    public void drop() {
        if (dragged.isPresent()) {
            dragged = OptionalInt.empty();
            revision++;
        }
    }

    public OptionalInt dragged() {
        return dragged;
    }

    /// Opens an empty slot where a dragged card would land; empty for none.
    public void gap(Optional<Gap> value) {
        if (!value.equals(gap)) {
            gap = Objects.requireNonNull(value, "value");
            revision++;
        }
    }

    public Optional<Gap> gap() {
        return gap;
    }

    public Camera camera() {
        return camera;
    }

    /// The piles beside the hands; a pile not in the map is not drawn.
    public Map<Pile, PileStack> piles() {
        return piles;
    }

    public void piles(Map<Pile, PileStack> value) {
        var copy = Map.copyOf(value);
        if (!copy.equals(piles)) {
            piles = copy;
            revision++;
        }
    }

    /// The piles a click acts on now: their top layers wear the mark rim, as the cards a click acts on
    /// do (ADR 0163).
    public Set<Pile> markedPiles() {
        return markedPiles;
    }

    public void markedPiles(Set<Pile> value) {
        var copy = Set.copyOf(value);
        if (!copy.equals(markedPiles)) {
            markedPiles = copy;
            revision++;
        }
    }

    /// The pile under the pointer, if any.
    public Optional<Pile> hoveredPile() {
        return hoveredPile;
    }

    /// Sets the pile under the pointer; returns whether it changed.
    public boolean hoverPile(Optional<Pile> value) {
        if (value.equals(hoveredPile)) {
            return false;
        }
        hoveredPile = Objects.requireNonNull(value, "value");
        revision++;
        return true;
    }

    /// Just over the top of `pile` as it lies now.
    private CardPose pileTop(Pile pile) {
        var stack = piles.get(pile);
        return BoardLayout.pileTop(pile, stack == null ? 0 : stack.count());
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
        springs.clear();
        turns.clear();
        emissions.clear();
        surfaces.clear();
        shake.clear();
        lights.clear();
        ribbons.clear();
        decals.clear();
        ripples.clear();
        impulses.clear();
        weathers.clear();
        epoch++;
    }

    /// Goes up each time the cards are placed at once ([#cards(List)]): nothing is on its way any
    /// more, so the renderer lets its particles go too (ADR 0071).
    public long epoch() {
        return epoch;
    }

    /// Replaces the cards and sends them on their way as `motion` says (see the class comment).
    ///
    /// @throws IllegalArgumentException when two share a key, or a lane is over its capacity
    public void cards(List<SceneCard> value, Motion motion) {
        double now = now();
        var tokens = motion.tokens();
        var shown = poses(now, false);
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
                    springs.remove(key);
                    turns.remove(key);
                    double travel = tokens.seconds(tokens.move());
                    tweens.put(key, play
                            ? new Tween(shown.get(key), start, travel, tokens.slam(), PLAY_ARC)
                            : new Tween(shown.get(key), start, travel, tokens.travel(), 0));
                    if (play) {
                        var landing = new VfxCue(EffectClass.DEPLOY, Flavor.PHYSICAL, key).withCard(card.card());
                        play(effects.effect(landing, card.look().gold(), false), key, start + travel, 1 / tokens.speed());
                    }
                }
            } else if (motion.entrances().containsKey(key)) {
                tweens.put(key, new Tween(pileTop(motion.entrances().get(key)), start,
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
            springs.remove(key);
            turns.remove(key);
            double start = now + motion.delay(key);
            var from = shown.get(key);
            var pile = motion.exits().get(key);
            ghosts.add(pile == null
                    ? new Ghost(gone, new Tween(from, start, tokens.seconds(tokens.fast()), tokens.leave(), 0), from.scaled(GONE_SCALE))
                    : new Ghost(gone, new Tween(from, start, tokens.seconds(tokens.move()), tokens.leave(), PILE_ARC),
                    pileTop(pile)));
        }
        revision++;
    }

    /// Asks for a burst of `emitter` at `origin` once the scene's clock reaches `at`; each burst has a
    /// seed of its own, in the order asked.
    public void emit(Emitter emitter, Vec3 origin, double at) {
        emissions.add(new Scheduled(emitter, OptionalInt.empty(), origin, at, nextSeed()));
    }

    /// Plays `effect` on the card with `key` from `at` on the scene's clock, its times `scale` times
    /// its own (1 / the speed setting): its bursts over the card where it is then, its surface tracks
    /// on it, its shakes on the camera.
    public void play(Effect effect, int key, double at, double scale) {
        play(effect, key, VfxCue.NO_SOURCE, at, scale);
    }

    /// Plays `effect` on the card with `key`, its layers on a source on `source` ([VfxCue#NO_SOURCE]
    /// for none: those are not played), from `at` on the scene's clock, its times `scale` times its
    /// own (ADR 0063, ADR 0064).
    public void play(Effect effect, int key, int source, double at, double scale) {
        for (var layer : effect.layers()) {
            switch (layer) {
                case Layer.Burst burst -> anchored(burst.anchor(), key, source).ifPresent(on ->
                        emissions.add(new Scheduled(burst.emitter(), OptionalInt.of(on), new Vec3(0, burst.lift(), 0),
                                at + burst.at() * scale, nextSeed())));
                case Layer.Track track -> anchored(track.anchor(), key, source)
                        .ifPresent(on -> surfaces.add(on, track, at, scale));
                case Layer.Shake s -> shake.add(s.amplitude(), at + s.at() * scale, s.duration() * scale);
                case Layer.Light light -> anchored(light.anchor(), key, source)
                        .ifPresent(on -> lights.add(on, light, at, scale));
                case Layer.Ribbon ribbon -> ribbons.add(source, key, ribbon, at, scale);
                case Layer.Decal decal -> decals.add(key, decal, at, scale);
                case Layer.Ripple ripple -> ripples.add(key, ripple, at, scale);
                case Layer.Impulse impulse -> impulses.add(impulse, at, scale);
            }
        }
        revision++;
    }

    /// Plays `cue` now, its card's entry for its moment or its class effect, in its flavor for the
    /// card's colour, at the motion tokens' speed; its source's layers when the source is on the
    /// table (ADR 0063, ADR 0070).
    public void play(VfxCue cue) {
        boolean gold = cards.stream().filter(card -> card.key() == cue.key()).findFirst()
                .map(card -> card.look().gold()).orElse(false);
        boolean sourced = cue.sourced() && cards.stream().anyMatch(card -> card.key() == cue.source());
        play(effects.effect(cue, gold, sourced), cue.key(), sourced ? cue.source() : VfxCue.NO_SOURCE, now(),
                1 / tokens.speed());
    }

    /// The cards' effect entries the scene plays cues and landings through (ADR 0070); the game's
    /// own by default.
    public void effects(CardEffects value) {
        effects = Objects.requireNonNull(value, "value");
    }

    /// The point lights shining at the scene's time (ADR 0064): the effects' and the rows' weather's
    /// (ADR 0069), the brightest first, at most [PointLights#MAX].
    public List<PointLight> lights() {
        var out = new ArrayList<>(lights.at(now(), positions(now())));
        out.addAll(weathers.lights(now()));
        out.sort(Comparator.comparingDouble(PointLight::brightness).reversed());
        return out.size() > PointLights.MAX ? List.copyOf(out.subList(0, PointLights.MAX)) : out;
    }

    /// The weather of each row from now on (ADR 0069): rows not in `value` have none. A change fades
    /// in and out over [Weathers#FADE].
    public void weather(Map<Lane, Weather> value) {
        if (weathers.set(value, now())) {
            revision++;
        }
    }

    /// `weather` acts on `lane` now: a burst over the row and a flash of its light.
    public void strike(Lane lane, Weather weather) {
        weathers.strike(lane, weather, now());
        revision++;
    }

    /// The rows' weather volumes at the scene's time.
    public List<RowVolume> volumes() {
        return weathers.volumes(now());
    }

    /// `board.frag`'s weather uniforms at the scene's time ([Weathers#ground]).
    public float[] ground() {
        return weathers.ground(now());
    }

    /// The ribbons at the scene's time.
    public List<RibbonPath> ribbons() {
        return ribbons.at(now(), positions(now()));
    }

    /// The marks on the table at the scene's time.
    public List<DecalMark> decals() {
        return decals.at(now(), positions(now()));
    }

    /// The shockwaves at the scene's time.
    public List<Wave> waves() {
        return ripples.at(now(), positions(now()));
    }

    /// What the screen impulses playing add up to at the scene's time (ADR 0067).
    public ScreenImpulse impulse() {
        return impulses.at(now());
    }

    /// Whether a panel (the picker, the inspect view, the browser) covers the board from now on: the
    /// board goes out of focus behind it, and back when it closes (ADR 0067).
    public void focus(boolean covered) {
        if (focus.set(covered, now())) {
            revision++;
        }
    }

    /// How far out of focus the board is at the scene's time, 0..1.
    public float focus() {
        return focus.amount(now());
    }

    /// Where the cards and ghosts are drawn (ADR 0064): at a time their clip covers, on the clip;
    /// otherwise where they are drawn at `now`.
    private Positions positions(double now) {
        var drawn = drawnPoses(now);
        var targets = targets();
        return (key, time) -> {
            var tween = tweens.get(key);
            if (tween != null && time < tween.end()) {
                var target = targets.get(key);
                if (target != null) {
                    return Optional.of(tween.at(time, target).position());
                }
            }
            for (var ghost : ghosts) {
                if (ghost.card().key() == key && time < ghost.tween().end()) {
                    return Optional.of(ghost.tween().at(time, ghost.to()).position());
                }
            }
            return Optional.ofNullable(drawn.get(key)).map(CardPose::position);
        };
    }

    private static OptionalInt anchored(Anchor anchor, int key, int source) {
        return switch (anchor) {
            case TARGET -> OptionalInt.of(key);
            case SOURCE -> source == VfxCue.NO_SOURCE ? OptionalInt.empty() : OptionalInt.of(source);
        };
    }

    /// The bursts due at `now`, taken out: the rows' weather's (ADR 0069), then the effects' in the
    /// order they were asked for: a burst over a card starts where the card is drawn now, and is
    /// dropped when the card is not there.
    public List<Emission> due(double now) {
        var weather = weathers.due(now);
        if (emissions.isEmpty()) {
            return weather;
        }
        var out = new ArrayList<Emission>(weather);
        Map<Integer, CardPose> poses = null;
        for (var it = emissions.iterator(); it.hasNext(); ) {
            var scheduled = it.next();
            if (scheduled.at() > now) {
                continue;
            }
            var origin = scheduled.point();
            if (scheduled.key().isPresent()) {
                if (poses == null) {
                    poses = drawnPoses(now);
                }
                var pose = poses.get(scheduled.key().getAsInt());
                if (pose == null) {
                    // The card is not on the table (a card created and kept out of the game).
                    it.remove();
                    continue;
                }
                origin = pose.position().plus(scheduled.point());
            }
            out.add(new Emission(scheduled.emitter(), origin, scheduled.at(), scheduled.seed()));
            it.remove();
        }
        return out;
    }

    /// How much of the card with `key` a dissolve has burned away at the scene's time, 0..1: the
    /// overlay leaves out the labels of a card burning (ADR 0063).
    public float dissolve(int key) {
        return surfaces.at(key, now()).dissolve();
    }

    /// The camera the board is drawn through at the scene's time: [#camera()] shaken by the effects
    /// playing. Picking and the overlay keep [#camera()].
    public Camera view() {
        var offset = shake.offset(now());
        if (offset.equals(Vec3.ZERO)) {
            return camera;
        }
        return camera.moved(offset);
    }

    private long nextSeed() {
        return 0x9E37_79B9_7F4A_7C15L * ++bursts;
    }

    /// Where every card and ghost is drawn at `now`, by key, without moving the springs.
    private Map<Integer, CardPose> drawnPoses(double now) {
        var out = new HashMap<>(poses(now, false));
        for (var ghost : ghosts) {
            out.putIfAbsent(ghost.card().key(), ghost.tween().at(now, ghost.to()));
        }
        return out;
    }

    /// Whether anything is on its way at the scene's time, a clip or a spring.
    public boolean animating() {
        if (settledAt() > now()) {
            return true;
        }
        var targets = targets();
        return springs.entrySet().stream().anyMatch(e -> targets.containsKey(e.getKey())
                && !e.getValue().resting(targets.get(e.getKey()).position()))
                || turns.entrySet().stream().anyMatch(e -> targets.containsKey(e.getKey())
                && !e.getValue().resting(new Vec3((float) targets.get(e.getKey()).pitch(), targets.get(e.getKey()).scale(), 0)));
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
        dragged = keep(dragged, keys);
        springs.keySet().retainAll(keys);
        turns.keySet().retainAll(keys);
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
    ///
    /// The player's hand is picked by its slots at rest, as if nothing were hovered (ADR 0079): a card
    /// is hovered when the pointer comes onto its slot, so the hover follows the pointer card by card,
    /// and neither the zoomed card nor its spread neighbours, all on their way, decide it. The hovered
    /// hand card keeps the hover while the pointer is on it as drawn, zoomed, or on its own slot
    /// (ADR 0083): its zoom reaches over its neighbours' slots, and a pointer moving on it must not hand
    /// the hover to a neighbour and back. Everything else is picked where it is drawn.
    public Optional<SceneCard> pick(double fx, double fy, double aspect) {
        return pick(fx, fy, aspect, hovered);
    }

    /// [#pick(double, double, double)] keeping `kept` as the hovered card would be kept: for a caller
    /// that cleared the hover before asking (ADR 0084), as the match's pointer does on every move.
    public Optional<SceneCard> pick(double fx, double fy, double aspect, OptionalInt kept) {
        var ray = camera.ray(fx, fy, aspect);
        double now = now();
        // Picking reads where the cards are drawn and never moves them: the caller may have cleared
        // the hover just before (ADR 0084), and a step now would pull the zoomed card back (ADR 0085).
        var live = live(now, false);
        var rest = targets(OptionalInt.empty());
        for (int i = 0; i < cards.size(); i++) {
            var card = cards.get(i);
            if (kept.equals(OptionalInt.of(card.key())) && atRestInHand(card, now)) {
                var own = List.of(live.get(i), new CardInstance(rest.get(card.key()).matrix(), card.look(), 0, 0));
                if (Picker.pick(ray, own).isPresent()) {
                    return Optional.of(card);
                }
            }
        }
        var slots = new ArrayList<CardInstance>();
        var slotCards = new ArrayList<Integer>();
        var drawn = new ArrayList<CardInstance>();
        var drawnCards = new ArrayList<Integer>();
        for (int i = 0; i < cards.size(); i++) {
            var card = cards.get(i);
            int key = card.key();
            if (atRestInHand(card, now)) {
                slots.add(new CardInstance(rest.get(key).matrix(), card.look(), 0, 0));
                slotCards.add(i);
                if (!kept.equals(OptionalInt.of(key))) {
                    continue;
                }
            }
            drawn.add(live.get(i));
            drawnCards.add(i);
        }
        var slot = Picker.pick(ray, slots);
        if (slot.isPresent()) {
            return Optional.of(cards.get(slotCards.get(slot.get().index())));
        }
        return Picker.pick(ray, drawn).map(hit -> cards.get(drawnCards.get(hit.index())));
    }

    /// Whether `card` is in the player's hand and not on a clip or dragged: picked by its slot.
    private boolean atRestInHand(SceneCard card, double now) {
        int key = card.key();
        var tween = tweens.get(key);
        return card.placement().equals(Placement.in(Lane.PLAYER_HAND)) && !dragged.equals(OptionalInt.of(key))
                && (tween == null || tween.done(now));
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
        var instances = live(now(), true);
        var out = new ArrayList<ScreenAnchor>(instances.size());
        for (int i = 0; i < instances.size(); i++) {
            var screen = camera.screen(instances.get(i).model().transformPoint(local), aspect);
            out.add(new ScreenAnchor(cards.get(i).key(), screen.x(), screen.y()));
        }
        return out;
    }

    /// One instance per card, in [#cards()] order, lifted and lit by hover and selection, where it is
    /// at the scene's time; then one per ghost; then the piles' layers, bottom up.
    public List<CardInstance> instances() {
        double now = now();
        var out = new ArrayList<>(live(now, true));
        ghosts.removeIf(ghost -> ghost.tween().done(now));
        var present = new HashSet<Integer>();
        cards.forEach(card -> present.add(card.key()));
        for (var ghost : ghosts) {
            int key = ghost.card().key();
            present.add(key);
            var surface = surfaces.at(key, now);
            out.add(new CardInstance(jolted(ghost.tween().at(now, ghost.to()), surface).matrix(), ghost.card().look(),
                    0, 0, 0, surface));
        }
        surfaces.retain(present);
        for (var pile : Pile.values()) {
            var stack = piles.get(pile);
            for (int layer = 0; stack != null && layer < stack.layers(); layer++) {
                // The top layer is the pile's face: marked when a click acts on it, lit and lifted under the
                // pointer, as a card on a row is (ADR 0163).
                boolean top = layer == stack.layers() - 1;
                boolean lit = top && hoveredPile.equals(Optional.of(pile));
                var pose = BoardLayout.pileLayer(pile, layer);
                if (lit) {
                    pose = new CardPose(pose.position().plus(new Vec3(0, HOVER_LIFT, 0)), pose.pitch(), pose.scale());
                }
                out.add(new CardInstance(pose.matrix(), stack.look(), lit ? 1 : 0, 0,
                        top && markedPiles.contains(pile) ? 1 : 0));
            }
        }
        return out;
    }

    /// The cards' instances at `now`, in [#cards()] order. With `step`, the springs move by the time
    /// since they last did: a frame steps them (its anchors and its instances), a pick never does, so a
    /// pick between frames with the hover cleared for a moment (ADR 0084) leaves them where they are
    /// (ADR 0085).
    private List<CardInstance> live(double now, boolean step) {
        var poses = poses(now, step);
        var out = new ArrayList<CardInstance>(cards.size());
        for (var card : cards) {
            int key = card.key();
            var surface = card.placement() instanceof Placement.InLane(var lane) && lane.isRow()
                    ? surfaces.at(key, now).withFrost(weathers.frost(lane, now)) : surfaces.at(key, now);
            out.add(new CardInstance(jolted(poses.get(key), surface).matrix(), card.look(),
                    hovered.equals(OptionalInt.of(key)) ? 1 : 0, selected.equals(OptionalInt.of(key)) ? 1 : 0,
                    marked.contains(key) ? 1 : 0, surface));
        }
        return out;
    }

    /// `pose` shaken by `surface`'s jolt.
    private static CardPose jolted(CardPose pose, CardSurface surface) {
        return surface.jolt().equals(Vec3.ZERO) ? pose
                : new CardPose(pose.position().plus(surface.jolt()), pose.pitch(), pose.scale());
    }

    /// Where each card is drawn at `now`, by key: on its tween while one runs, else on its spring
    /// towards its target. With `step`, the springs move by the time since they last did.
    private Map<Integer, CardPose> poses(double now, boolean step) {
        double dt = step && !Double.isNaN(lastStep) ? Math.max(0, now - lastStep) : 0;
        if (step && (Double.isNaN(lastStep) || now > lastStep)) {
            lastStep = now;
        }
        var targets = targets();
        var out = new HashMap<Integer, CardPose>();
        for (var card : cards) {
            int key = card.key();
            var target = targets.get(key);
            var tween = tweens.get(key);
            if (tween != null && tween.done(now)) {
                tweens.remove(key);
                tween = null;
            }
            CardPose pose;
            if (tween != null) {
                pose = tween.at(now, target);
                springs.remove(key);
                turns.remove(key);
            } else {
                var spring = springs.computeIfAbsent(key,
                        _ -> new Spring(target.position(), tokens.springStiffness(), tokens.springDamping()));
                var goal = new Vec3((float) target.pitch(), target.scale(), 0);
                var turn = turns.computeIfAbsent(key,
                        _ -> new Spring(goal, tokens.springStiffness(), tokens.springDamping()));
                var turned = turn.step(goal, dt);
                pose = new CardPose(spring.step(target.position(), dt), turned.x(), turned.y());
            }
            out.put(key, pose);
        }
        return out;
    }

    /// Where each card belongs, by key: in its lane (closed up behind a dragged card, opened at the
    /// gap, spread around the hovered hand card), lifted by hover and selection; a dragged card over
    /// the pointer.
    private Map<Integer, CardPose> targets() {
        return targets(hovered);
    }

    /// [#targets()] as if `hovered` were the hovered card.
    private Map<Integer, CardPose> targets(OptionalInt hovered) {
        Map<Lane, Integer> counts = new EnumMap<>(Lane.class);
        for (var card : cards) {
            if (card.placement() instanceof Placement.InLane(var lane) && !dragged.equals(OptionalInt.of(card.key()))) {
                counts.merge(lane, 1, Integer::sum);
            }
        }
        var open = gap.filter(g -> counts.getOrDefault(g.lane(), 0) < g.lane().capacity());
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
                out.put(key, CardPose.of(dragPoint.plus(new Vec3(0, DRAG_HEIGHT, 0)), -Math.PI / 2 + DRAG_TILT));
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
