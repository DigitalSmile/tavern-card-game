package io.github.digitalsmile.tavern.render.weather;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;

import java.nio.ByteBuffer;
import java.util.Objects;

/// The volume of a row's weather drawn now (ADR 0069; design system 5, `row_effect`: "row volume:
/// layered noise, tint, light"): [#LAYERS] quads over the row, each one instance of `row_effect`.
///
/// @param amount how far it has faded in, 0..1
/// @param age    seconds since it came, for its drift
/// @param flash  how bright a lightning flash or a strike lights it now, 0 for none
public record RowVolume(Lane lane, Weather weather, float amount, float age, float flash) {

    /// The quads a volume is drawn in, one over the other.
    public static final int LAYERS = 3;
    /// The bytes of one layer's instance.
    public static final int STRIDE = 64;
    /// How far a volume reaches past its row, across and along it.
    static final float MARGIN_X = 0.2f;
    static final float MARGIN_Z = 0.15f;

    public RowVolume {
        Objects.requireNonNull(lane, "lane");
        Objects.requireNonNull(weather, "weather");
        if (!lane.isRow()) {
            throw new IllegalArgumentException(lane + " is not a row");
        }
    }

    /// Writes layer `layer`'s [#STRIDE] bytes: its place `(x, z, half width, half depth)`, `(layer,
    /// code, amount, age)`, the haze and its density, and `(glow, flash, 0, 0)`.
    public void put(ByteBuffer out, int layer) {
        var preset = weather.preset();
        out.putFloat(0).putFloat(BoardLayout.laneZ(lane))
                .putFloat(BoardLayout.ROW_HALF_WIDTH + MARGIN_X).putFloat(BoardLayout.ROW_HALF_DEPTH + MARGIN_Z);
        out.putFloat(layer).putFloat(weather.code()).putFloat(amount).putFloat(age);
        out.putFloat(preset.haze().x()).putFloat(preset.haze().y()).putFloat(preset.haze().z()).putFloat(preset.density());
        out.putFloat(preset.glow()).putFloat(flash).putFloat(0).putFloat(0);
    }
}
