package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.render.token.ColorTokens;

/// The colours of the board's flat signs (ADR 0046, ADR 0056: the scores, crowns and coin are the
/// scene's, in `render.sign.SignPalette`), from the colour tokens (design system 1.1, ADR 0042), as
/// opaque ARGB unless said otherwise.
///
/// @param player   the viewer's side: a banner's cloth on its turn (`side-player`)
/// @param opponent the other side's (`side-opponent`)
/// @param edge     hairlines and rims (`gold-700`)
/// @param text     labels and counts (`text-100`)
/// @param disc     the dark ground of a plaque (`ink-900`, translucent)
/// @param cloth    a banner won (`banner`)
/// @param trim     a banner's edging (`banner-trim`)
/// @param type     a banner's letters (`banner-type-top`)
/// @param neutral  a drawn round's banner (`ink-700`)
public record OverlayInks(int player, int opponent, int edge, int text, int disc, int cloth, int trim, int type,
                          int neutral) {

    public static OverlayInks of(ColorTokens tokens) {
        return new OverlayInks(opaque(tokens, "side-player"), opaque(tokens, "side-opponent"), opaque(tokens, "gold-700"),
                opaque(tokens, "text-100"), 0xD0000000 | rgb(tokens, "ink-900"), opaque(tokens, "banner"),
                opaque(tokens, "banner-trim"), opaque(tokens, "banner-type-top"), opaque(tokens, "ink-700"));
    }

    /// The side colour of `seat`.
    public int side(TableSide seat) {
        return seat == TableSide.PLAYER ? player : opponent;
    }

    /// `argb` with its alpha multiplied by `alpha` (0..1).
    public static int fade(int argb, double alpha) {
        int a = (int) Math.round((argb >>> 24) * Math.clamp(alpha, 0, 1));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static int opaque(ColorTokens tokens, String name) {
        return 0xFF000000 | rgb(tokens, name);
    }

    private static int rgb(ColorTokens tokens, String name) {
        return tokens.find(name).orElseThrow(() -> new IllegalArgumentException("no colour token " + name)).rgb();
    }
}
