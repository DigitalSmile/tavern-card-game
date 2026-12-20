package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.anim.Spring;
import io.github.digitalsmile.tavern.render.anim.Tween;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.vfx.Positions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// How a scene's cards move towards where they belong (their targets, [SceneLayout]): the clips a
/// move sends them on (ADR 0044), from where they are drawn, from a pile or popping in, the ghosts of
/// gone cards on their way out to a pile or shrinking away, and the springs every card follows its
/// target on between those moves (ADR 0045, `spring-ui`), its position on one and its pitch and scale
/// on another.
///
/// It holds no cards of its own: each call is given the scene's cards and their targets.
final class CardMotion {

    /// How high a played card arcs between the hand and its slot: 0.6 card widths (design system 7).
    static final float PLAY_ARC = 0.6f * CardMesh.WIDTH;
    /// How high a card arcs to or from a pile.
    static final float PILE_ARC = 0.25f;
    /// The scale a spawned card pops in from, and a banished one shrinks to.
    static final float POP_SCALE = 0.6f;
    static final float GONE_SCALE = 0.05f;

    private final Map<Integer, Tween> tweens = new HashMap<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private final Map<Integer, Spring> springs = new HashMap<>();
    /// The pitch (x) and scale (y) of each card, on springs like its position.
    private final Map<Integer, Spring> turns = new HashMap<>();
    private MotionTokens tokens = MotionTokens.bundled();
    private double lastStep = Double.NaN;

    /// A card gone from the scene, on its way out.
    record Ghost(SceneCard card, Tween tween, CardPose to) {
    }

    /// The cards as a move found them: by key, where each was drawn and where each belonged.
    record Before(Map<Integer, SceneCard> cards, Map<Integer, CardPose> shown, Map<Integer, CardPose> targets) {
    }

    /// A card played from a hand onto a row lands at `at` on the scene's clock: the deploy impact
    /// plays there, its times `scale` times its own.
    record Landing(SceneCard card, double at, double scale) {
    }

    /// The motion tokens the springs follow (the clips take theirs from each [Motion]).
    void tokens(MotionTokens value) {
        tokens = value;
    }

    /// Stops everything: no clip, no ghost, no spring.
    void clear() {
        tweens.clear();
        ghosts.clear();
        springs.clear();
        turns.clear();
    }

    /// Drops the springs of cards whose keys are not in `keys`.
    void retain(Set<Integer> keys) {
        springs.keySet().retainAll(keys);
        turns.keySet().retainAll(keys);
    }

    /// `cards` with their `targets` as they are at `now`, before a move: see [#send].
    Before before(List<SceneCard> cards, Map<Integer, CardPose> targets, double now) {
        var shown = poses(cards, targets, now, false);
        var old = new HashMap<Integer, SceneCard>();
        cards.forEach(card -> old.put(card.key(), card));
        return new Before(old, shown, targets);
    }

    /// Sends `cards`, the scene's cards now, towards `after`, their targets now, as `motion` says:
    /// every card whose target changed travels from where it was drawn `before`, a card played from a
    /// hand onto a row on the slam with an arc; a new card comes in from its pile in `piles` or pops
    /// in; a gone card leaves as a ghost for its pile or shrinks away. Returns the landings of the
    /// cards played onto rows, in `cards` order.
    List<Landing> send(Before before, List<SceneCard> cards, Map<Integer, CardPose> after, Motion motion, double now,
                       Map<Pile, PileStack> piles) {
        var tokens = motion.tokens();
        var shown = before.shown();
        var old = before.cards();
        var landings = new ArrayList<Landing>();
        for (var card : cards) {
            int key = card.key();
            double start = now + motion.delay(key);
            var target = after.get(key);
            if (shown.containsKey(key)) {
                if (!target.equals(before.targets().get(key))) {
                    boolean play = isHand(old.get(key).placement()) && isRow(card.placement());
                    springs.remove(key);
                    turns.remove(key);
                    double travel = tokens.seconds(tokens.move());
                    tweens.put(key, play
                            ? new Tween(shown.get(key), start, travel, tokens.slam(), PLAY_ARC)
                            : new Tween(shown.get(key), start, travel, tokens.travel(), 0));
                    if (play) {
                        landings.add(new Landing(card, start + travel, 1 / tokens.speed()));
                    }
                }
            } else if (motion.entrances().containsKey(key)) {
                tweens.put(key, new Tween(pileTop(piles, motion.entrances().get(key)), start,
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
                    pileTop(piles, pile)));
        }
        return landings;
    }

    /// Just over the top of `pile` as it lies in `piles`.
    private static CardPose pileTop(Map<Pile, PileStack> piles, Pile pile) {
        var stack = piles.get(pile);
        return BoardLayout.pileTop(pile, stack == null ? 0 : stack.count());
    }

    /// The ghosts still on their way at `now`; the ones arrived are let go.
    List<Ghost> ghosts(double now) {
        ghosts.removeIf(ghost -> ghost.tween().done(now));
        return Collections.unmodifiableList(ghosts);
    }

    /// Whether the card with `key` is on a clip at `now`.
    boolean onClip(int key, double now) {
        var tween = tweens.get(key);
        return tween != null && !tween.done(now);
    }

    /// Where `cards` and the ghosts are drawn (ADR 0064): at a time their clip covers, on the clip;
    /// otherwise where they are drawn at `now`.
    Positions positions(List<SceneCard> cards, Map<Integer, CardPose> targets, double now) {
        var drawn = drawnPoses(cards, targets, now);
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

    /// Where every card and ghost is drawn at `now`, by key, without moving the springs.
    Map<Integer, CardPose> drawnPoses(List<SceneCard> cards, Map<Integer, CardPose> targets, double now) {
        var out = new HashMap<>(poses(cards, targets, now, false));
        for (var ghost : ghosts) {
            out.putIfAbsent(ghost.card().key(), ghost.tween().at(now, ghost.to()));
        }
        return out;
    }

    /// Whether a spring of one of the cards with `targets` is still on its way to its target.
    boolean springing(Map<Integer, CardPose> targets) {
        return springs.entrySet().stream().anyMatch(e -> targets.containsKey(e.getKey())
                && !e.getValue().resting(targets.get(e.getKey()).position()))
                || turns.entrySet().stream().anyMatch(e -> targets.containsKey(e.getKey())
                && !e.getValue().resting(new Vec3((float) targets.get(e.getKey()).pitch(), targets.get(e.getKey()).scale(), 0)));
    }

    /// The time at which everything on its way has arrived; any past time when nothing moves.
    double settledAt() {
        double end = Double.NEGATIVE_INFINITY;
        for (var tween : tweens.values()) {
            end = Math.max(end, tween.end());
        }
        for (var ghost : ghosts) {
            end = Math.max(end, ghost.tween().end());
        }
        return end;
    }

    /// Where each of `cards` is drawn at `now`, by key: on its tween while one runs, else on its
    /// spring towards its target in `targets`. With `step`, the springs move by the time since they
    /// last did.
    Map<Integer, CardPose> poses(List<SceneCard> cards, Map<Integer, CardPose> targets, double now, boolean step) {
        double dt = step && !Double.isNaN(lastStep) ? Math.max(0, now - lastStep) : 0;
        if (step && (Double.isNaN(lastStep) || now > lastStep)) {
            lastStep = now;
        }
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

    private static boolean isHand(Placement placement) {
        return placement instanceof Placement.InLane(var lane) && !lane.isRow();
    }

    private static boolean isRow(Placement placement) {
        return placement instanceof Placement.InLane(var lane) && lane.isRow();
    }
}
