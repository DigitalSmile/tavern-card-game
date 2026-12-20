package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.token.ColorTokens;

/// The colours of the board's signs (ADR 0056), from the colour tokens (design system 1.1, ADR 0042),
/// as albedo for the lit props and colours for the digits, 0 to 1.
///
/// @param near     the near side: its medallion, the coin's face, its rows' rims (`side-player`)
/// @param far      the far side's (`side-opponent`)
/// @param leading  the leading total's digits and trim (`gold-200`)
/// @param trailing the trailing total's digits (`score-trailing`)
/// @param crown    a crown won (`crown`), its band (`crown-shade`) and gem (`gem`)
/// @param band     a won crown's band
/// @param gem      a won crown's gem
/// @param unlit    a crown not won yet (`text-500`)
/// @param edge     trims and rims (`gold-700`)
/// @param turn     the coin's glow on the near side's turn (`turn-active`)
/// @param text     counts on tiles and diamonds (`text-100`)
/// @param ground   the dark ground behind a count (`ink-900`)
/// @param neutral  the coin before the toss (`ink-700`)
public record SignPalette(Vec3 near, Vec3 far, Vec3 leading, Vec3 trailing, Vec3 crown, Vec3 band, Vec3 gem,
                          Vec3 unlit, Vec3 edge, Vec3 turn, Vec3 text, Vec3 ground, Vec3 neutral) {

    public static SignPalette of(ColorTokens tokens) {
        return new SignPalette(colour(tokens, "side-player"), colour(tokens, "side-opponent"), colour(tokens, "gold-200"),
                colour(tokens, "score-trailing"), colour(tokens, "crown"), colour(tokens, "crown-shade"),
                colour(tokens, "gem"), colour(tokens, "text-500"), colour(tokens, "gold-700"),
                colour(tokens, "turn-active"), colour(tokens, "text-100"), colour(tokens, "ink-900"),
                colour(tokens, "ink-700"));
    }

    /// The bundled tokens' palette.
    public static SignPalette bundled() {
        return of(ColorTokens.bundled());
    }

    public Vec3 side(Side side) {
        return side == Side.NEAR ? near : far;
    }

    private static Vec3 colour(ColorTokens tokens, String name) {
        int rgb = tokens.find(name).orElseThrow(() -> new IllegalArgumentException("no colour token " + name)).rgb();
        return new Vec3((rgb >>> 16 & 0xFF) / 255f, (rgb >>> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f);
    }
}
