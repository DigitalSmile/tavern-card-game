package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.particle.Emission;
import io.github.digitalsmile.tavern.render.particle.Emitter;
import io.github.digitalsmile.tavern.render.vfx.CardSurface;
import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.ScreenImpulse;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.weather.RowVolume;
import io.github.digitalsmile.tavern.render.weather.Weather;
import io.github.digitalsmile.tavern.render.weather.Weathers;

import java.util.ArrayList;
import java.util.EnumMap;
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
///
/// The scene is a facade: it holds the cards, the piles, the camera and the clock, and moves its
/// [#revision()] on every change; what the player is doing is a [SceneInput], where each card belongs
/// is worked out by [SceneLayout], how the cards get there is a [CardMotion], what the effects play
/// is an [EffectPlayback], and what a pointer picks is a [ScenePicker]. It puts their parts together
/// into the instances drawn.
public final class BoardScene {

    private final Camera camera;
    private final DoubleSupplier clock;
    private List<SceneCard> cards = List.of();
    private MotionTokens tokens = MotionTokens.bundled();
    private Map<Pile, PileStack> piles = Map.of();
    private final SceneInput input = new SceneInput();
    private final CardMotion cardMotion = new CardMotion();
    private final EffectPlayback playback = new EffectPlayback();
    private long revision;
    private long epoch;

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
        cardMotion.tokens(tokens);
    }

    /// Lifts the card with `key` off its lane to float over `point`, a point of the surface under
    /// the pointer; its lane closes up behind it.
    public void drag(int key, Vec3 point) {
        input.drag(key, point);
        revision++;
    }

    /// Lets go of the dragged card: it goes back to its lane, unless the cards say otherwise.
    public void drop() {
        if (input.drop()) {
            revision++;
        }
    }

    public OptionalInt dragged() {
        return input.dragged();
    }

    /// Opens an empty slot where a dragged card would land; empty for none.
    public void gap(Optional<Gap> value) {
        if (input.gap(value)) {
            revision++;
        }
    }

    public Optional<Gap> gap() {
        return input.gap();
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
        return input.markedPiles();
    }

    public void markedPiles(Set<Pile> value) {
        if (input.markedPiles(value)) {
            revision++;
        }
    }

    /// The pile under the pointer, if any.
    public Optional<Pile> hoveredPile() {
        return input.hoveredPile();
    }

    /// Sets the pile under the pointer; returns whether it changed.
    public boolean hoverPile(Optional<Pile> value) {
        if (!input.hoverPile(value)) {
            return false;
        }
        revision++;
        return true;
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
        cardMotion.clear();
        playback.clear();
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
        var before = cardMotion.before(cards, targets(), now);
        place(value);
        for (var landing : cardMotion.send(before, cards, targets(), motion, now, piles)) {
            var card = landing.card();
            var cue = new VfxCue(EffectClass.DEPLOY, Flavor.PHYSICAL, card.key()).withCard(card.card());
            play(playback.effect(cue, card.look().gold(), false), card.key(), landing.at(), landing.scale());
        }
        revision++;
    }

    /// Asks for a burst of `emitter` at `origin` once the scene's clock reaches `at`; each burst has a
    /// seed of its own, in the order asked.
    public void emit(Emitter emitter, Vec3 origin, double at) {
        playback.emit(emitter, origin, at);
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
        playback.play(effect, key, source, at, scale);
        revision++;
    }

    /// Plays `cue` now, its card's entry for its moment or its class effect, in its flavor for the
    /// card's colour, at the motion tokens' speed; its source's layers when the source is on the
    /// table (ADR 0063, ADR 0070).
    public void play(VfxCue cue) {
        boolean gold = cards.stream().filter(card -> card.key() == cue.key()).findFirst()
                .map(card -> card.look().gold()).orElse(false);
        boolean sourced = cue.sourced() && cards.stream().anyMatch(card -> card.key() == cue.source());
        play(playback.effect(cue, gold, sourced), cue.key(), sourced ? cue.source() : VfxCue.NO_SOURCE, now(),
                1 / tokens.speed());
    }

    /// The cards' effect entries the scene plays cues and landings through (ADR 0070); the game's
    /// own by default.
    public void effects(CardEffects value) {
        playback.effects(value);
    }

    /// What the effects draw at the scene's time, the cards' positions worked out once: the point lights
    /// (ADR 0064; the effects' and the rows' weather's, ADR 0069), the ribbons, the marks on the table and
    /// the shockwaves.
    public VfxFrame vfx() {
        double now = now();
        return playback.vfx(now, cardMotion.positions(cards, targets(), now));
    }

    /// The weather of each row from now on (ADR 0069): rows not in `value` have none. A change fades
    /// in and out over [Weathers#FADE].
    public void weather(Map<Lane, Weather> value) {
        if (playback.weather(value, now())) {
            revision++;
        }
    }

    /// `weather` acts on `lane` now: a burst over the row and a flash of its light.
    public void strike(Lane lane, Weather weather) {
        playback.strike(lane, weather, now());
        revision++;
    }

    /// The rows' weather volumes at the scene's time.
    public List<RowVolume> volumes() {
        return playback.volumes(now());
    }

    /// `board.frag`'s weather uniforms at the scene's time ([Weathers#ground]).
    public float[] ground() {
        return playback.ground(now());
    }

    /// What the screen impulses playing add up to at the scene's time (ADR 0067).
    public ScreenImpulse impulse() {
        return playback.impulse(now());
    }

    /// Whether a panel (the picker, the inspect view, the browser) covers the board from now on: the
    /// board goes out of focus behind it, and back when it closes (ADR 0067).
    public void focus(boolean covered) {
        if (playback.focus(covered, now())) {
            revision++;
        }
    }

    /// How far out of focus the board is at the scene's time, 0..1.
    public float focus() {
        return playback.focus(now());
    }

    /// The bursts due at `now`, taken out: the rows' weather's (ADR 0069), then the effects' in the
    /// order they were asked for: a burst over a card starts where the card is drawn now, and is
    /// dropped when the card is not there.
    public List<Emission> due(double now) {
        return playback.due(now, () -> cardMotion.drawnPoses(cards, targets(), now));
    }

    /// How much of the card with `key` a dissolve has burned away at the scene's time, 0..1: the
    /// overlay leaves out the labels of a card burning (ADR 0063).
    public float dissolve(int key) {
        return playback.surface(key, now()).dissolve();
    }

    /// The camera the board is drawn through at the scene's time: [#camera()] shaken by the effects
    /// playing. Picking and the overlay keep [#camera()].
    public Camera view() {
        var offset = playback.shake(now());
        if (offset.equals(Vec3.ZERO)) {
            return camera;
        }
        return camera.moved(offset);
    }

    /// Whether anything is on its way at the scene's time, a clip or a spring.
    boolean animating() {
        if (settledAt() > now()) {
            return true;
        }
        return cardMotion.springing(targets());
    }

    /// The time at which everything on its way has arrived; any past time when nothing moves.
    public double settledAt() {
        return cardMotion.settledAt();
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
        input.retain(keys);
        cardMotion.retain(keys);
        revision++;
    }

    public OptionalInt hovered() {
        return input.hovered();
    }

    public OptionalInt selected() {
        return input.selected();
    }

    /// Sets the hovered card's key; empty for none. Returns whether it changed.
    public boolean hover(OptionalInt key) {
        if (!input.hover(key)) {
            return false;
        }
        revision++;
        return true;
    }

    /// Selects `key`, or clears the selection when it is already selected.
    public void toggleSelected(int key) {
        input.toggleSelected(key);
        revision++;
    }

    public void clearSelection() {
        if (input.clearSelection()) {
            revision++;
        }
    }

    /// The cards drawn with a mark rim: the ones the player can act on now. Keys not in the scene
    /// are ignored.
    public Set<Integer> marked() {
        return input.marked();
    }

    public void marked(Set<Integer> keys) {
        if (input.marked(keys)) {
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
        return pick(fx, fy, aspect, input.hovered());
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
        return new ScenePicker(cards, live, rest, card -> atRestInHand(card, now)).pick(ray, kept);
    }

    /// Whether `card` is in the player's hand and not on a clip or dragged: picked by its slot.
    private boolean atRestInHand(SceneCard card, double now) {
        int key = card.key();
        return card.placement().equals(Placement.in(Lane.PLAYER_HAND)) && !input.dragged().equals(OptionalInt.of(key))
                && !cardMotion.onClip(key, now);
    }

    /// Where the screen position `(fx, fy)` of a view of `aspect` meets the play surface (y = 0), or
    /// empty when it looks above the horizon.
    public Optional<Vec3> surface(double fx, double fy, double aspect) {
        return ScenePicker.surface(camera.ray(fx, fy, aspect));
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
        var ghosts = cardMotion.ghosts(now);
        var present = new HashSet<Integer>();
        cards.forEach(card -> present.add(card.key()));
        for (var ghost : ghosts) {
            int key = ghost.card().key();
            present.add(key);
            var surface = playback.surface(key, now);
            out.add(new CardInstance(jolted(ghost.tween().at(now, ghost.to()), surface).matrix(), ghost.card().look(),
                    0, 0, 0, surface));
        }
        playback.retainSurfaces(present);
        var markedPiles = input.markedPiles();
        var hoveredPile = input.hoveredPile();
        for (var pile : Pile.values()) {
            var stack = piles.get(pile);
            for (int layer = 0; stack != null && layer < stack.layers(); layer++) {
                // The top layer is the pile's face: marked when a click acts on it, lit and lifted under the
                // pointer, as a card on a row is (ADR 0163).
                boolean top = layer == stack.layers() - 1;
                boolean lit = top && hoveredPile.equals(Optional.of(pile));
                var pose = BoardLayout.pileLayer(pile, layer);
                if (lit) {
                    pose = new CardPose(pose.position().plus(new Vec3(0, SceneLayout.HOVER_LIFT, 0)), pose.pitch(),
                            pose.scale());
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
        var poses = cardMotion.poses(cards, targets(), now, step);
        var hovered = input.hovered();
        var selected = input.selected();
        var marked = input.marked();
        var out = new ArrayList<CardInstance>(cards.size());
        for (var card : cards) {
            int key = card.key();
            var surface = playback.surface(card, now);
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

    /// Where each card belongs, by key ([SceneLayout]).
    private Map<Integer, CardPose> targets() {
        return targets(input.hovered());
    }

    /// [#targets()] as if `hovered` were the hovered card.
    private Map<Integer, CardPose> targets(OptionalInt hovered) {
        return SceneLayout.targets(cards, input, hovered, camera);
    }
}
