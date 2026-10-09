package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.math.Vec3;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/// One layer of a drafted effect (ADR 0140), as the entry's file writes it: one line of JSON in the
/// members [io.github.digitalsmile.gwent.render.vfx.card.EntryCodec] reads.
public sealed interface DraftLayer {

    /// The layer's line, e.g. `{"type": "burst", "emitter": "sparks", …}`.
    String json();

    /// A burst of `emitter` (`sparks`, `motes`, `ring`, `shards`, `droplets` with a colour and a
    /// count; `embers`, `ash` with a count; `light-dust` with neither), `motes` also with a `life`.
    record Burst(String emitter, Optional<Vec3> colour, int count, Optional<Life> life, float lift, float at)
            implements DraftLayer {

        public Burst {
            Objects.requireNonNull(emitter, "emitter");
            Objects.requireNonNull(colour, "colour");
            Objects.requireNonNull(life, "life");
        }

        /// A coloured burst: sparks, a ring, shards, droplets.
        public static Burst of(String emitter, Vec3 colour, int count, float lift, float at) {
            return new Burst(emitter, Optional.of(colour), count, Optional.empty(), lift, at);
        }

        /// Motes of `colour` living `min` to `max` seconds.
        public static Burst motes(Vec3 colour, int count, float min, float max, float at) {
            return new Burst("motes", Optional.of(colour), count, Optional.of(new Life(min, max)), 0.05f, at);
        }

        /// Embers or ash: their colour is their own.
        public static Burst uncoloured(String emitter, int count, float at) {
            return new Burst(emitter, Optional.empty(), count, Optional.empty(), 0.05f, at);
        }

        /// A light puff of the landing's dust.
        public static Burst lightDust(float at) {
            return new Burst("light-dust", Optional.empty(), 0, Optional.empty(), 0, at);
        }

        @Override
        public String json() {
            var out = new StringBuilder("{\"type\": \"burst\", \"emitter\": \"" + emitter + "\"");
            colour.ifPresent(rgb -> out.append(", \"colour\": ").append(rgb(rgb)));
            if (!emitter.equals("light-dust")) {
                out.append(", \"count\": ").append(count);
            }
            life.ifPresent(range -> out.append(", \"life\": [").append(number(range.min())).append(", ")
                    .append(number(range.max())).append("]"));
            if (lift != 0) {
                out.append(", \"lift\": ").append(number(lift));
            }
            return out.append(", \"at\": ").append(number(at)).append("}").toString();
        }
    }

    /// How long a mote lives, in seconds.
    record Life(float min, float max) {
    }

    /// A card-surface track: `flash`, `glow`, `sweep`, `jolt`.
    record Track(String kind, Vec3 colour, float strength, float at, float duration) implements DraftLayer {

        public Track {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(colour, "colour");
        }

        @Override
        public String json() {
            return "{\"type\": \"track\", \"kind\": \"" + kind + "\", \"colour\": " + rgb(colour) + ", \"strength\": "
                    + number(strength) + ", \"at\": " + number(at) + ", \"duration\": " + number(duration) + "}";
        }
    }

    /// A dynamic light over the card.
    record Light(Vec3 colour, float radius, float at, float duration) implements DraftLayer {

        public Light {
            Objects.requireNonNull(colour, "colour");
        }

        @Override
        public String json() {
            return "{\"type\": \"light\", \"colour\": " + rgb(colour) + ", \"radius\": " + number(radius)
                    + ", \"lift\": 0.4, \"at\": " + number(at) + ", \"duration\": " + number(duration) + "}";
        }
    }

    /// The table's shake.
    record Shake(float amplitude, float at, float duration) implements DraftLayer {

        @Override
        public String json() {
            return "{\"type\": \"shake\", \"amplitude\": " + number(amplitude) + ", \"at\": " + number(at)
                    + ", \"duration\": " + number(duration) + "}";
        }
    }

    /// `[r, g, b]` with the fewest digits that read back the same float.
    static String rgb(Vec3 colour) {
        return "[" + number(colour.x()) + ", " + number(colour.y()) + ", " + number(colour.z()) + "]";
    }

    /// `0.05`, `1`, `2.2`: the float's shortest decimal, without trailing zeros.
    static String number(float value) {
        return new BigDecimal(Float.toString(value)).stripTrailingZeros().toPlainString();
    }
}
