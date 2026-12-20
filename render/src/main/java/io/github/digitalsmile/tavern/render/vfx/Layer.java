package io.github.digitalsmile.tavern.render.vfx;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Emitter;

import java.util.Objects;

/// One layer of an [Effect] (design system 6: "a composition of emitters, ribbons, decals, lights,
/// distortion, card-surface parameter tracks, camera shake and a sound cue"; ADR 0063, ADR 0064,
/// ADR 0067), starting `at` seconds into the effect at speed ×1, on the cue's target unless it says
/// otherwise.
public sealed interface Layer {

    /// When it starts, in seconds from the effect's start.
    double at();

    /// When it ends.
    double end();

    /// A burst of particles over a card, `lift` above its centre.
    record Burst(Emitter emitter, float lift, double at, Anchor anchor) implements Layer {

        public Burst {
            Objects.requireNonNull(emitter, "emitter");
            Objects.requireNonNull(anchor, "anchor");
            if (at < 0) {
                throw new IllegalArgumentException("a burst at " + at);
            }
        }

        /// A burst over the target.
        public Burst(Emitter emitter, float lift, double at) {
            this(emitter, lift, at, Anchor.TARGET);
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
    record Track(SurfaceKind kind, Vec3 colour, float strength, double at, double duration, Anchor anchor)
            implements Layer {

        public Track {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(colour, "colour");
            Objects.requireNonNull(anchor, "anchor");
            if (at < 0 || !(duration > 0) || strength < 0) {
                throw new IllegalArgumentException(kind + " at " + at + " for " + duration + ", strength " + strength);
            }
        }

        /// A track on the target.
        public Track(SurfaceKind kind, Vec3 colour, float strength, double at, double duration) {
            this(kind, colour, strength, at, duration, Anchor.TARGET);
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

    /// A point light over a card (design system 4, "dynamic lights: impacts, fire, lightning"),
    /// `lift` above it: its full `colour` (HDR, intensity included) at once, dying away
    /// quadratically, reaching `radius` world units.
    record Light(Vec3 colour, float radius, float lift, double at, double duration, Anchor anchor) implements Layer {

        public Light {
            Objects.requireNonNull(colour, "colour");
            Objects.requireNonNull(anchor, "anchor");
            if (at < 0 || !(duration > 0) || !(radius > 0)) {
                throw new IllegalArgumentException("a light of radius " + radius + " at " + at + " for " + duration);
            }
        }

        /// A light over the target.
        public Light(Vec3 colour, float radius, float lift, double at, double duration) {
            this(colour, radius, lift, at, duration, Anchor.TARGET);
        }

        @Override
        public double end() {
            return at + duration;
        }
    }

    /// A ribbon of light (design system 4, "ribbons and trails"), `width` world units at its head
    /// and nothing at its tail: a projectile from the source to the target arcing `arc` high, or a
    /// trail behind the target as it travels. HDR and additive.
    record Ribbon(RibbonKind kind, Vec3 colour, float width, float arc, double at, double duration)
            implements Layer {

        public Ribbon {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(colour, "colour");
            if (at < 0 || !(duration > 0) || !(width > 0) || arc < 0) {
                throw new IllegalArgumentException(kind + " ribbon " + width + " wide at " + at + " for " + duration);
            }
        }

        @Override
        public double end() {
            return at + duration + Ribbons.FADE;
        }
    }

    /// A mark on the table under the target (design system 4, "decals: board-projected marks with
    /// lifetime fade"), `size` world units across, fading out over its `life`.
    record Decal(DecalKind kind, float size, double at, double life) implements Layer {

        public Decal {
            Objects.requireNonNull(kind, "kind");
            if (at < 0 || !(life > 0) || !(size > 0)) {
                throw new IllegalArgumentException(kind + " decal " + size + " at " + at + " for " + life);
            }
        }

        @Override
        public double end() {
            return at + life;
        }
    }

    /// A shockwave of refraction from the target across the screen (design system 4, "distortion:
    /// heat, frost shimmer, shield, shockwave"): a ring growing to `radius` world units, bending the
    /// picture by `strength` (a share of the screen's height) and fading as it grows.
    record Ripple(float strength, float radius, double at, double duration) implements Layer {

        public Ripple {
            if (at < 0 || !(duration > 0) || !(radius > 0) || strength < 0) {
                throw new IllegalArgumentException("a ripple of " + strength + " to " + radius + " at " + at);
            }
        }

        @Override
        public double end() {
            return at + duration;
        }
    }

    /// A screen impulse (ADR 0067; design system 6.2, a leader ability's "vignette pulse, chromatic
    /// impulse"): the whole picture changed by `strength` at its peak, rising quickly and dying away
    /// over `duration`. Not on a card.
    record Impulse(ImpulseKind kind, float strength, double at, double duration) implements Layer {

        public Impulse {
            Objects.requireNonNull(kind, "kind");
            if (at < 0 || !(duration > 0) || !(strength >= 0)) {
                throw new IllegalArgumentException(kind + " impulse of " + strength + " at " + at + " for " + duration);
            }
        }

        @Override
        public double end() {
            return at + duration;
        }
    }
}
