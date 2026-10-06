package io.github.digitalsmile.gwent.render.vfx;

import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.particle.Emitter;

import java.util.Objects;

/// One layer of an [Effect] (design system 6: "a composition of emitters, ribbons, decals, lights,
/// distortion, card-surface parameter tracks, camera shake and a sound cue"; ADR 0063), starting `at`
/// seconds into the effect at speed ×1.
public sealed interface Layer {

    /// When it starts, in seconds from the effect's start.
    double at();

    /// When it ends.
    double end();

    /// A burst of particles over the effect's card, `lift` above its centre.
    record Burst(Emitter emitter, float lift, double at) implements Layer {

        public Burst {
            Objects.requireNonNull(emitter, "emitter");
            if (at < 0) {
                throw new IllegalArgumentException("a burst at " + at);
            }
        }

        @Override
        public double end() {
            return at + emitter.life().max();
        }
    }

    /// A card-surface parameter track on the effect's card.
    ///
    /// @param colour   its light, HDR
    /// @param strength how strong at its peak: the flash's brightness, the jolt's reach in world units
    record Track(SurfaceKind kind, Vec3 colour, float strength, double at, double duration) implements Layer {

        public Track {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(colour, "colour");
            if (at < 0 || !(duration > 0) || strength < 0) {
                throw new IllegalArgumentException(kind + " at " + at + " for " + duration + ", strength " + strength);
            }
        }

        @Override
        public double end() {
            return at + duration;
        }
    }

    /// The camera shaken, `amplitude` world units at its start, dying away over `duration`.
    record Shake(float amplitude, double at, double duration) implements Layer {

        public Shake {
            if (at < 0 || !(duration > 0) || amplitude < 0) {
                throw new IllegalArgumentException("a shake of " + amplitude + " at " + at + " for " + duration);
            }
        }

        @Override
        public double end() {
            return at + duration;
        }
    }
}
