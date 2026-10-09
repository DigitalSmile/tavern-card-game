package io.github.digitalsmile.gwent.render.weather;

import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.particle.Emitter;
import io.github.digitalsmile.gwent.render.particle.EmitterShape;
import io.github.digitalsmile.gwent.render.particle.Range;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/// The row effects the board draws (ADR 0069; design system 6.4), as the scene knows them: `:app`
/// maps the rules' row effects onto them. Each is a [WeatherPreset] of the one template; its code
/// ([#code]) tells `board.frag` and `row_effect.frag` which ground and volume to draw.
public enum Weather {
    /// "Ice creeping over the ground mask, cold mist, snow particles, frost on cards."
    FROST,
    /// "Layered soft volume, low contrast."
    FOG,
    /// "Streak particles, ripple normals, wet ground."
    RAIN,
    /// "Rain plus lightning flashes with a dynamic light."
    STORM,
    /// Embers falling through a red light over scorched, glowing ground (it took the design's Blood Moon
    /// look while the rules had no Blood Moon).
    CATACLYSM,
    /// "Green gas, ignition burst when triggered."
    DRAGONS_DREAM,
    /// The design's Blood Moon: "red light volume, moon glow", the ground stained dark red (ADR 0111).
    BLOOD_MOON;

    /// The row's width and depth, which the falling particles cover.
    static final float ROW_WIDTH = 2 * BoardLayout.ROW_HALF_WIDTH;
    static final float ROW_DEPTH = 2 * BoardLayout.ROW_HALF_DEPTH;

    /// What the shaders read: the ordinal plus one, 0 for no weather.
    public int code() {
        return ordinal() + 1;
    }

    /// Its preset.
    public WeatherPreset preset() {
        return Presets.ALL.get(this);
    }

    /// The presets, made once.
    private static final class Presets {
        static final Map<Weather, WeatherPreset> ALL;

        static {
            var all = new EnumMap<Weather, WeatherPreset>(Weather.class);
            for (var weather : values()) {
                all.put(weather, weather.build());
            }
            ALL = Collections.unmodifiableMap(all);
        }
    }

    private WeatherPreset build() {
        return switch (this) {
            case FROST -> new WeatherPreset(new Vec3(0.78f, 0.88f, 1.0f), 0.32f, 0.1f, Optional.of(snow()), 0.3,
                    new Vec3(0.35f, 0.55f, 0.9f), false, 0.85f, shards(new Vec3(1.4f, 1.8f, 2.4f)));
            case FOG -> new WeatherPreset(new Vec3(0.62f, 0.62f, 0.6f), 0.7f, 0.05f, Optional.empty(), 1,
                    Vec3.ZERO, false, 0, puff(new Vec3(0.5f, 0.5f, 0.48f)));
            case RAIN -> new WeatherPreset(new Vec3(0.38f, 0.43f, 0.5f), 0.22f, 0, Optional.of(rain(80)), 0.1,
                    Vec3.ZERO, false, 0, splash());
            case STORM -> new WeatherPreset(new Vec3(0.24f, 0.26f, 0.32f), 0.38f, 0, Optional.of(rain(130)), 0.1,
                    new Vec3(2.2f, 2.4f, 3.2f), true, 0, splash());
            case CATACLYSM -> new WeatherPreset(new Vec3(0.75f, 0.12f, 0.06f), 0.32f, 0.55f, Optional.of(cinders()),
                    0.25, new Vec3(1.8f, 0.3f, 0.14f), false, 0, embers());
            case DRAGONS_DREAM -> new WeatherPreset(new Vec3(0.35f, 0.65f, 0.2f), 0.4f, 0.4f, Optional.of(spores()),
                    0.3, new Vec3(0.4f, 0.9f, 0.25f), false, 0, ignition());
            case BLOOD_MOON -> new WeatherPreset(new Vec3(0.5f, 0.04f, 0.06f), 0.3f, 0.7f, Optional.empty(), 1,
                    new Vec3(1.5f, 0.12f, 0.2f), false, 0, embers());
        };
    }

    /// Snow drifting down over the row from a little above the cards.
    private static Emitter snow() {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 10, Range.of(1.6f, 2.4f), Range.of(0, 0.05f),
                Range.of(-0.25f, -0.1f), 0.08f, 0.05f, 0.4f, Range.of(0.025f, 0.045f), 1, new Vec3(1.3f, 1.4f, 1.6f),
                0.5f);
    }

    /// Rain falling fast in streaks.
    private static Emitter rain(int count) {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, count, Range.of(0.22f, 0.3f), Range.of(0),
                Range.of(-4.5f, -3.5f), 0, 2, 0, Range.of(0.008f, 0.012f), 1, new Vec3(0.55f, 0.6f, 0.7f), 0.2f,
                0.05f);
    }

    /// Cinders drifting down, glowing.
    private static Emitter cinders() {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 8, Range.of(1.0f, 1.6f), Range.of(0, 0.1f),
                Range.of(-0.6f, -0.3f), 0.15f, 0.1f, 0.3f, Range.of(0.02f, 0.035f), 0.6f, new Vec3(2.6f, 0.8f, 0.2f), 0);
    }

    /// Spores of green gas rising slowly from the row.
    private static Emitter spores() {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 8, Range.of(1.4f, 2.2f), Range.of(0, 0.05f),
                Range.of(0.08f, 0.2f), 0.06f, -0.02f, 0.4f, Range.of(0.06f, 0.12f), 2.0f, new Vec3(0.3f, 0.8f, 0.2f),
                0.15f);
    }

    /// Ice shards thrown up over the row: frost biting.
    private static Emitter shards(Vec3 colour) {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 60, Range.of(0.4f, 0.7f), Range.of(0.2f, 0.6f),
                Range.of(0.6f, 1.3f), 0.2f, 4.0f, 1.0f, Range.of(0.025f, 0.045f), 0.5f, colour, 0.2f);
    }

    /// A slow billow over the row.
    private static Emitter puff(Vec3 colour) {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 40, Range.of(1.0f, 1.6f), Range.of(0.1f, 0.3f),
                Range.of(0.05f, 0.2f), 0.05f, 0, 1.0f, Range.of(0.25f, 0.4f), 2.0f, colour, 0.25f);
    }

    /// Rain splashing up off the row.
    private static Emitter splash() {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 80, Range.of(0.25f, 0.4f), Range.of(0.1f, 0.4f),
                Range.of(0.5f, 1.0f), 0.1f, 5.0f, 0.5f, Range.of(0.012f, 0.02f), 0.6f, new Vec3(0.9f, 1.0f, 1.2f), 0.2f);
    }

    /// Embers bursting over the row.
    private static Emitter embers() {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 80, Range.of(0.5f, 0.9f), Range.of(0.2f, 0.5f),
                Range.of(0.6f, 1.4f), 0.3f, 2.0f, 1.0f, Range.of(0.025f, 0.05f), 0.4f, new Vec3(3.0f, 1.0f, 0.25f), 0);
    }

    /// The gas igniting: flames thrown up all along the row.
    private static Emitter ignition() {
        return new Emitter(EmitterShape.DISC, ROW_WIDTH, ROW_DEPTH, 160, Range.of(0.4f, 0.8f), Range.of(0.2f, 0.6f),
                Range.of(0.8f, 1.8f), 0.3f, -0.5f, 1.5f, Range.of(0.06f, 0.12f), 1.8f, new Vec3(3.2f, 1.4f, 0.3f), 0);
    }
}
