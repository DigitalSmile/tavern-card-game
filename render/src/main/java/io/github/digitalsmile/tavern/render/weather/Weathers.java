package io.github.digitalsmile.tavern.render.weather;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Emission;
import io.github.digitalsmile.tavern.render.vfx.PointLight;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;

/// The row effects on the board (ADR 0069; design system 6.4): which [Weather] each row has, fading
/// in over [#FADE] when it comes and out when it goes, and what it adds to the scene at a time:
///
/// - bursts of its falling (or rising) particles every [WeatherPreset#every] seconds ([#due]);
/// - its light over the row, steady or in lightning flashes ([#lights]);
/// - the frost on the cards in its row ([#frost]);
/// - the ground under it and its volume over it, which the shaders draw ([#ground], [#volumes]);
/// - its strikes when it acts ([#strike]): a burst over the row and a flash of its light.
///
/// Deterministic: the same changes at the same times give the same bursts and flashes.
public final class Weathers {

    /// Seconds a row's weather takes to come and to go.
    public static final double FADE = 0.6;
    /// The rows in the order the ground's uniforms list them.
    public static final List<Lane> ROWS = List.of(Lane.OPPONENT_RANGED, Lane.OPPONENT_MELEE, Lane.PLAYER_MELEE,
            Lane.PLAYER_RANGED);
    /// The floats [#ground] makes: one `float4` per row.
    public static final int GROUND_FLOATS = 4 * 4;
    /// How high over its row falling particles start, and rising ones.
    static final float FALL_HEIGHT = 1.4f;
    static final float RISE_HEIGHT = 0.05f;
    /// Where a row's light hangs over its centre, and how far it reaches.
    static final float LIGHT_HEIGHT = 2.4f;
    static final float LIGHT_REACH = 5.5f;
    /// A steady light's share of its colour.
    static final float STEADY = 0.6f;
    /// How long a strike's flash lasts, and how bright it is over the light's colour.
    static final double STRIKE = 0.35;
    static final float STRIKE_FLASH = 1.6f;
    /// Lightning: one flash in each period, at a place in it drawn from the weather's seed, lasting
    /// [#FLASH].
    static final double LIGHTNING_PERIOD = 3.2;
    static final double FLASH = 0.25;
    /// A backlog of bursts older than this is skipped, not caught up.
    static final double BACKLOG = 1.0;

    private final List<Playing> playing = new ArrayList<>();
    private final List<Emission> strikes = new ArrayList<>();
    private final List<Struck> struck = new ArrayList<>();
    private long seeds;

    private static final class Playing {
        final Lane lane;
        final Weather weather;
        final double since;
        final long seed;
        double until = Double.POSITIVE_INFINITY;
        double next;

        Playing(Lane lane, Weather weather, double since, long seed) {
            this.lane = lane;
            this.weather = weather;
            this.since = since;
            this.seed = seed;
            this.next = since;
        }

        float amount(double now) {
            double in = Math.clamp((now - since) / FADE, 0, 1);
            double out = Math.clamp(1 - (now - until) / FADE, 0, 1);
            return (float) Math.min(in, out);
        }
    }

    /// A strike's flash over its row.
    private record Struck(Lane lane, Weather weather, double at) {
    }

    /// The weather of each row from `now` on, as `value` says (rows only; a row not in it has
    /// none). A row whose weather changes fades the old one out as the new one fades in. Returns
    /// whether anything changed.
    public boolean set(Map<Lane, Weather> value, double now) {
        Objects.requireNonNull(value, "value");
        boolean changed = false;
        for (var lane : ROWS) {
            var wanted = value.get(lane);
            var on = on(lane);
            if (on != null && on.weather == wanted) {
                continue;
            }
            if (on != null) {
                on.until = now;
                changed = true;
            }
            if (wanted != null) {
                playing.add(new Playing(lane, wanted, now, nextSeed()));
                changed = true;
            }
        }
        playing.removeIf(p -> now >= p.until + FADE);
        return changed;
    }

    /// The weather `lane` has now, if any (not one fading out).
    public Optional<Weather> of(Lane lane) {
        return Optional.ofNullable(on(lane)).map(p -> p.weather);
    }

    private Playing on(Lane lane) {
        for (var p : playing) {
            if (p.lane == lane && p.until == Double.POSITIVE_INFINITY) {
                return p;
            }
        }
        return null;
    }

    /// `weather` acts on `lane` at `now` (design system 6.4, "ignition burst when triggered"): its
    /// strike bursts over the row, and its light flashes.
    public void strike(Lane lane, Weather weather, double now) {
        Objects.requireNonNull(lane, "lane");
        Objects.requireNonNull(weather, "weather");
        strikes.add(new Emission(weather.preset().strike(), centre(lane, RISE_HEIGHT), now, nextSeed()));
        struck.add(new Struck(lane, weather, now));
    }

    /// The bursts due at `now`, taken out: each weather's falling particles every so often, thinned
    /// as it fades, and the strikes asked for.
    public List<Emission> due(double now) {
        var out = new ArrayList<Emission>();
        for (var it = strikes.iterator(); it.hasNext(); ) {
            var strike = it.next();
            if (strike.at() <= now) {
                out.add(strike);
                it.remove();
            }
        }
        for (var p : playing) {
            var preset = p.weather.preset();
            if (preset.fall().isEmpty()) {
                continue;
            }
            var emitter = preset.fall().get();
            if (p.next < now - BACKLOG) {
                p.next = now;
            }
            while (p.next <= now) {
                float amount = p.amount(p.next);
                int count = Math.round(emitter.count() * amount);
                if (count > 0) {
                    boolean falls = emitter.rise().max() < 0;
                    out.add(new Emission(emitter.withCount(count), centre(p.lane, falls ? FALL_HEIGHT : RISE_HEIGHT),
                            p.next, p.seed ^ Double.doubleToLongBits(p.next)));
                }
                p.next += preset.every();
            }
        }
        return out;
    }

    /// The rows' lights at `now`: steady, or in lightning flashes, each brighter in a strike.
    public List<PointLight> lights(double now) {
        struck.removeIf(s -> now >= s.at() + STRIKE);
        var out = new ArrayList<PointLight>();
        var lit = EnumSet.noneOf(Lane.class);
        for (var p : playing) {
            var preset = p.weather.preset();
            if (!preset.lit() || !lit.add(p.lane)) {
                continue;
            }
            float level = preset.flicker() ? lightning(now - p.since, p.seed) : STEADY;
            level = level * p.amount(now) + strike(p.lane, now);
            if (level > 0) {
                out.add(light(p.lane, preset.light().times(level)));
            }
        }
        for (var s : struck) {
            // A strike on a row its weather has left: the ignition of a Dragon's Dream that ran out.
            if (s.weather().preset().lit() && lit.add(s.lane())) {
                out.add(light(s.lane(), s.weather().preset().light().times(strike(s.lane(), now))));
            }
        }
        return out;
    }

    /// How much frost the weather of `lane` lays on its cards at `now`, 0..1.
    public float frost(Lane lane, double now) {
        float out = 0;
        for (var p : playing) {
            if (p.lane == lane) {
                out = Math.max(out, p.weather.preset().frost() * p.amount(now));
            }
        }
        return out;
    }

    /// `board.frag`'s weather uniforms at `now`: per row of [#ROWS], `(code, amount, age, z)` of its
    /// strongest weather, code 0 for none.
    public float[] ground(double now) {
        var out = new float[GROUND_FLOATS];
        for (int i = 0; i < ROWS.size(); i++) {
            var lane = ROWS.get(i);
            Playing strongest = null;
            for (var p : playing) {
                if (p.lane == lane && p.amount(now) > 0 && (strongest == null || p.amount(now) > strongest.amount(now))) {
                    strongest = p;
                }
            }
            out[4 * i + 3] = BoardLayout.laneZ(lane);
            if (strongest != null) {
                out[4 * i] = strongest.weather.code();
                out[4 * i + 1] = strongest.amount(now);
                out[4 * i + 2] = (float) (now - strongest.since);
            }
        }
        return out;
    }

    /// The rows' volumes at `now`, of every weather fading in, on or out.
    public List<RowVolume> volumes(double now) {
        var out = new ArrayList<RowVolume>();
        for (var p : playing) {
            float amount = p.amount(now);
            if (amount > 0 && p.weather.preset().density() > 0) {
                float flash = (p.weather.preset().flicker() ? lightning(now - p.since, p.seed) * amount : 0)
                        + strike(p.lane, now);
                out.add(new RowVolume(p.lane, p.weather, amount, (float) (now - p.since), flash));
            }
        }
        return out;
    }

    /// Lets every weather go at once.
    public void clear() {
        playing.clear();
        strikes.clear();
        struck.clear();
    }

    /// A strike's flash on `lane` at `now`, 0 when none.
    private float strike(Lane lane, double now) {
        float out = 0;
        for (var s : struck) {
            double t = (now - s.at()) / STRIKE;
            if (s.lane() == lane && t >= 0 && t < 1) {
                out = Math.max(out, (float) ((1 - t) * (1 - t)) * STRIKE_FLASH);
            }
        }
        return out;
    }

    /// Lightning `age` seconds into a storm of `seed`: a flash in each [#LIGHTNING_PERIOD], at
    /// a place drawn from the seed, dying away with a flicker; 0 between flashes.
    static float lightning(double age, long seed) {
        if (age < 0) {
            return 0;
        }
        long period = (long) Math.floor(age / LIGHTNING_PERIOD);
        float out = 0;
        for (long k = Math.max(0, period - 1); k <= period; k++) {
            double at = k * LIGHTNING_PERIOD + 0.4 + 2.2 * new SplittableRandom(seed * 31 + k).nextDouble();
            double dt = age - at;
            if (dt >= 0 && dt < FLASH) {
                double fade = 1 - dt / FLASH;
                out = Math.max(out, (float) (fade * fade * (0.65 + 0.35 * Math.cos(dt * 90))));
            }
        }
        return out;
    }

    private static PointLight light(Lane lane, Vec3 colour) {
        return new PointLight(centre(lane, LIGHT_HEIGHT), colour, LIGHT_REACH);
    }

    /// The middle of `lane`, `height` over the table.
    static Vec3 centre(Lane lane, float height) {
        return new Vec3(0, height, BoardLayout.laneZ(lane));
    }

    private long nextSeed() {
        return 0xD1B5_4A32_D192_ED03L * ++seeds;
    }
}
