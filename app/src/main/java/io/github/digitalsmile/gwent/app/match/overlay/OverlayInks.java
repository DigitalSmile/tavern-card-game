package io.github.digitalsmile.gwent.app.match.overlay;

import io.github.digitalsmile.gwent.app.match.view.Seat;
import io.github.digitalsmile.gwent.render.token.ColorTokens;

/// The colours of the board's signs (ADR 0046), from the colour tokens (design system 1.1,
/// ADR 0042), as opaque ARGB unless said otherwise.
///
/// @param player     the viewer's side: score ribbon, coin face, row ring (`side-player`)
/// @param opponent   the other side's (`side-opponent`)
/// @param leading    the leading total's digits (`gold-200`)
/// @param trailing   the trailing total's digits (`score-trailing`)
/// @param crown      a crown won (`crown`), its shade (`crown-shade`) and gem (`gem`)
/// @param crownShade a won crown's shade
/// @param gem        a won crown's gem
/// @param unlit      a crown not won yet (`text-500`)
/// @param edge       hairlines and rims (`gold-700`)
/// @param turn       the coin's glow on the viewer's turn (`turn-active`)
/// @param text       labels and counts (`text-100`)
/// @param disc       the dark ground behind numbers (`ink-900`, translucent)
/// @param cloth      a banner won (`banner`)
/// @param trim       a banner's edging (`banner-trim`)
/// @param type       a banner's letters (`banner-type-top`)
/// @param neutral    a drawn round's banner, the coin before the toss (`ink-700`)
public record OverlayInks(int player, int opponent, int leading, int trailing, int crown, int crownShade, int gem,
                          int unlit, int edge, int turn, int text, int disc, int cloth, int trim, int type, int neutral) {

    public static OverlayInks of(ColorTokens tokens) {
        return new OverlayInks(opaque(tokens, "side-player"), opaque(tokens, "side-opponent"), opaque(tokens, "gold-200"),
                opaque(tokens, "score-trailing"), opaque(tokens, "crown"), opaque(tokens, "crown-shade"),
                opaque(tokens, "gem"), opaque(tokens, "text-500"), opaque(tokens, "gold-700"),
                opaque(tokens, "turn-active"), opaque(tokens, "text-100"), 0xD0000000 | rgb(tokens, "ink-900"),
                opaque(tokens, "banner"), opaque(tokens, "banner-trim"), opaque(tokens, "banner-type-top"),
                opaque(tokens, "ink-700"));
    }

    /// The side colour of `seat`.
    public int side(Seat seat) {
        return seat == Seat.PLAYER ? player : opponent;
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
