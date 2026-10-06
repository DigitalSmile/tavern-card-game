package io.github.digitalsmile.gwent.render.light;

import io.github.digitalsmile.gwent.render.math.Vec3;

import java.util.Objects;

/// The lights of a board (ADR 0052; design system 2.3): a warm directional key light that casts the
/// shadows, a hemisphere fill (sky from above, ground from below) and a cool rim light from behind
/// that catches edges. Colours are linear RGB already multiplied by their intensity, for a picture
/// without tone mapping (the HDR pipeline comes later): the design system's ratios, scaled by
/// `exposure` so the board keeps the brightness it had.
///
/// @param toKey  towards the key light, world space, length 1
/// @param key    the key light's colour × intensity
/// @param sky    the fill from above
/// @param ground the fill from below
/// @param toRim  towards the rim light, length 1
/// @param rim    the rim light's colour × intensity
public record LightRig(Vec3 toKey, Vec3 key, Vec3 sky, Vec3 ground, Vec3 toRim, Vec3 rim) {

    /// Floats [#put] writes: six float4s.
    public static final int FLOATS = 24;

    public LightRig {
        Objects.requireNonNull(toKey, "toKey");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(sky, "sky");
        Objects.requireNonNull(ground, "ground");
        Objects.requireNonNull(toRim, "toRim");
        Objects.requireNonNull(rim, "rim");
        if (Math.abs(toKey.length() - 1) > 1e-4 || Math.abs(toRim.length() - 1) > 1e-4) {
            throw new IllegalArgumentException("light directions have length 1");
        }
    }

    /// The blockout board's rig (design system 2.3): key `#FFD9A8` at azimuth −35° and elevation
    /// 55°; sky `#5B6B80` × 0.35, ground `#2A2018` × 0.2; rim `#8FB4FF` × 0.6 from the far side.
    public static LightRig blockout() {
        double exposure = 2.9;
        return new LightRig(direction(-35, 55), rgb(0xFFD9A8, 0.72), rgb(0x5B6B80, 0.35 * exposure),
                rgb(0x2A2018, 0.2 * exposure), direction(160, 25), rgb(0x8FB4FF, 0.6));
    }

    /// The direction towards a light at `azimuth` degrees (0 towards the player, +z; negative to the
    /// left, -x) and `elevation` degrees above the board.
    public static Vec3 direction(double azimuth, double elevation) {
        double a = Math.toRadians(azimuth);
        double e = Math.toRadians(elevation);
        return Vec3.of(Math.sin(a) * Math.cos(e), Math.sin(e), Math.cos(a) * Math.cos(e)).normalized();
    }

    /// `0xRRGGBB` as linear-ish RGB in 0..1, times `intensity`.
    public static Vec3 rgb(int rgb, double intensity) {
        return Vec3.of((rgb >> 16 & 0xFF) / 255.0 * intensity, (rgb >> 8 & 0xFF) / 255.0 * intensity,
                (rgb & 0xFF) / 255.0 * intensity);
    }

    /// Writes the rig as the shaders' `Rig` struct begins (`lighting.hlsli`): `toKey, key, sky,
    /// ground, toRim, rim`, each a float4 with w = 0, into `out` from `at`.
    public void put(float[] out, int at) {
        var parts = new Vec3[]{toKey, key, sky, ground, toRim, rim};
        for (int i = 0; i < parts.length; i++) {
            out[at + 4 * i] = parts[i].x();
            out[at + 4 * i + 1] = parts[i].y();
            out[at + 4 * i + 2] = parts[i].z();
            out[at + 4 * i + 3] = 0;
        }
    }
}
