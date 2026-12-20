package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Emission;
import io.github.digitalsmile.tavern.render.particle.Emitter;
import io.github.digitalsmile.tavern.render.post.FocusFade;
import io.github.digitalsmile.tavern.render.vfx.Anchor;
import io.github.digitalsmile.tavern.render.vfx.CameraShake;
import io.github.digitalsmile.tavern.render.vfx.CardSurface;
import io.github.digitalsmile.tavern.render.vfx.Decals;
import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.Impulses;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import io.github.digitalsmile.tavern.render.vfx.PointLight;
import io.github.digitalsmile.tavern.render.vfx.PointLights;
import io.github.digitalsmile.tavern.render.vfx.Positions;
import io.github.digitalsmile.tavern.render.vfx.Ribbons;
import io.github.digitalsmile.tavern.render.vfx.Ripples;
import io.github.digitalsmile.tavern.render.vfx.ScreenImpulse;
import io.github.digitalsmile.tavern.render.vfx.SurfaceTracks;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.weather.RowVolume;
import io.github.digitalsmile.tavern.render.weather.Weather;
import io.github.digitalsmile.tavern.render.weather.Weathers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;

/// What a scene's effects are playing (ADR 0061, ADR 0063, ADR 0064, ADR 0067, ADR 0069): the bursts
/// asked for and not yet due, each with a seed of its own in the order asked, the surface tracks on the
/// cards, the camera's shakes, the point lights, the ribbons, the marks on the table, the shockwaves,
/// the screen impulses, the board's focus and the rows' weather; and the cards' effect entries the cues
/// are played through (ADR 0070).
///
/// Times are the scene's clock, in seconds, given with each call; where the cards are is given too.
final class EffectPlayback {

    private CardEffects effects = CardEffects.bundled();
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

    /// A burst asked for: at a point, or over a card (its centre, `point` above it) when it is there.
    private record Scheduled(Emitter emitter, OptionalInt key, Vec3 point, double at, long seed) {
    }

    void effects(CardEffects value) {
        effects = Objects.requireNonNull(value, "value");
    }

    /// The effect `cue` plays on a gold card or a bronze one, `sourced` when its source is on the
    /// board ([CardEffects#effect]).
    Effect effect(VfxCue cue, boolean gold, boolean sourced) {
        return effects.effect(cue, gold, sourced);
    }

    /// Stops everything playing and the weather; the focus stays.
    void clear() {
        emissions.clear();
        surfaces.clear();
        shake.clear();
        lights.clear();
        ribbons.clear();
        decals.clear();
        ripples.clear();
        impulses.clear();
        weathers.clear();
    }

    /// Asks for a burst of `emitter` at `origin` at `at`.
    void emit(Emitter emitter, Vec3 origin, double at) {
        emissions.add(new Scheduled(emitter, OptionalInt.empty(), origin, at, nextSeed()));
    }

    /// Plays `effect` on the card with `key`, its layers on a source on `source` ([VfxCue#NO_SOURCE]
    /// for none: those are not played), from `at`, its times `scale` times its own.
    void play(Effect effect, int key, int source, double at, double scale) {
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
    }

    /// What the effects draw at `now`, the cards being `at`.
    VfxFrame vfx(double now, Positions at) {
        return new VfxFrame(now, lights(now, at), ribbons.at(now, at), decals.at(now, at), ripples.at(now, at));
    }

    /// The effects' and the weather's point lights at `now`, the brightest first, at most [PointLights#MAX].
    private List<PointLight> lights(double now, Positions at) {
        var out = new ArrayList<>(lights.at(now, at));
        out.addAll(weathers.lights(now));
        out.sort(Comparator.comparingDouble(PointLight::brightness).reversed());
        return out.size() > PointLights.MAX ? out.subList(0, PointLights.MAX) : out;
    }

    /// Sets the rows' weather from `now` on; returns whether it changed.
    boolean weather(Map<Lane, Weather> value, double now) {
        return weathers.set(value, now);
    }

    void strike(Lane lane, Weather weather, double now) {
        weathers.strike(lane, weather, now);
    }

    List<RowVolume> volumes(double now) {
        return weathers.volumes(now);
    }

    float[] ground(double now) {
        return weathers.ground(now);
    }

    ScreenImpulse impulse(double now) {
        return impulses.at(now);
    }

    /// Whether a panel covers the board from `now` on; returns whether it changed.
    boolean focus(boolean covered, double now) {
        return focus.set(covered, now);
    }

    float focus(double now) {
        return focus.amount(now);
    }

    /// Where the camera is shaken to at `now`.
    Vec3 shake(double now) {
        return shake.offset(now);
    }

    /// What the surface tracks do to `card` at `now`, with the frost of its row's weather when it is
    /// on a row.
    CardSurface surface(SceneCard card, double now) {
        int key = card.key();
        return card.placement() instanceof Placement.InLane(var lane) && lane.isRow()
                ? surfaces.at(key, now).withFrost(weathers.frost(lane, now)) : surfaces.at(key, now);
    }

    /// What the surface tracks do to the card with `key` at `now`.
    CardSurface surface(int key, double now) {
        return surfaces.at(key, now);
    }

    /// Lets the surface tracks of cards whose keys are not in `keys` go.
    void retainSurfaces(Set<Integer> keys) {
        surfaces.retain(keys);
    }

    private static OptionalInt anchored(Anchor anchor, int key, int source) {
        return switch (anchor) {
            case TARGET -> OptionalInt.of(key);
            case SOURCE -> source == VfxCue.NO_SOURCE ? OptionalInt.empty() : OptionalInt.of(source);
        };
    }

    /// The bursts due at `now`, taken out: the rows' weather's, then the effects' in the order they
    /// were asked for: a burst over a card starts where the card is drawn now (`drawn`, asked once
    /// and only when such a burst is due), and is dropped when the card is not there.
    List<Emission> due(double now, Supplier<Map<Integer, CardPose>> drawn) {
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
                    poses = drawn.get();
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

    private long nextSeed() {
        return 0x9E37_79B9_7F4A_7C15L * ++bursts;
    }
}
