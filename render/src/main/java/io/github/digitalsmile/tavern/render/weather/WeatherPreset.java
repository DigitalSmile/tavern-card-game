package io.github.digitalsmile.tavern.render.weather;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Emitter;

import java.util.Objects;
import java.util.Optional;

/// One preset of design system 6.4's row-effect template (ADR 0069): "ground blend mask, volume
/// layers, particles, light". The ground mask is drawn by `board.frag` by the [Weather] itself.
///
/// @param haze    the volume's colour, premultiplied by nothing: what its layers tint towards
/// @param density how much of what is behind the volume's thickest layer hides, 0..1
/// @param glow    how much of the haze is its own light, 0..1 (a gas, a red moon), rather than lit
/// @param fall    the particles it lets fall (or rise) over its row, if any
/// @param every   seconds between two bursts of `fall`
/// @param light   its light over the row, HDR; zero for none
/// @param flicker whether the light comes in lightning flashes rather than steadily
/// @param frost   how much frost it lays on the cards in its row, 0..1
/// @param strike  what bursts over the row when it acts (design system 6.4: "ignition burst when
///                triggered")
public record WeatherPreset(Vec3 haze, float density, float glow, Optional<Emitter> fall, double every, Vec3 light,
                            boolean flicker, float frost, Emitter strike) {

    public WeatherPreset {
        Objects.requireNonNull(haze, "haze");
        Objects.requireNonNull(fall, "fall");
        Objects.requireNonNull(light, "light");
        Objects.requireNonNull(strike, "strike");
        if (!(density >= 0 && density <= 1) || !(glow >= 0 && glow <= 1) || !(every > 0)
                || !(frost >= 0 && frost <= 1)) {
            throw new IllegalArgumentException("density " + density + ", glow " + glow + ", every " + every
                    + ", frost " + frost);
        }
    }

    /// Whether it lights its row.
    public boolean lit() {
        return !light.equals(Vec3.ZERO);
    }
}
