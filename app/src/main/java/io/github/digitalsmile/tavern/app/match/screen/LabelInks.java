package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.render.token.ColorTokens;

/// The colours of the numbers drawn over the cards, from the colour tokens (design system 1.1,
/// ADR 0042), as opaque ARGB.
///
/// @param power   power at its printed value (`digit`)
/// @param boosted power above it (`boost`)
/// @param damaged power below it (`damage`)
/// @param armor   armor (`armor`)
/// @param disc    the disc behind a number (`ink-900`, translucent)
/// @param counter charges and cooldowns (`counter`, ADR 0046)
/// @param shield  the Shield status's ward (`shield`, ADR 0055)
/// @param target  the outline of a row a row question lets the player click (`target-valid`, ADR 0125)
public record LabelInks(int power, int boosted, int damaged, int armor, int disc, int counter, int shield,
                        int target) {

    public static LabelInks of(ColorTokens tokens) {
        return new LabelInks(opaque(tokens, "digit"), opaque(tokens, "boost"), opaque(tokens, "damage"),
                opaque(tokens, "armor"), 0xD0000000 | rgb(tokens, "ink-900"), opaque(tokens, "counter"),
                opaque(tokens, "shield"), opaque(tokens, "target-valid"));
    }

    /// The ink of a power `delta` above (positive) or below (negative) the printed value.
    public int power(int delta) {
        return delta > 0 ? boosted : delta < 0 ? damaged : power;
    }

    private static int opaque(ColorTokens tokens, String name) {
        return 0xFF000000 | rgb(tokens, name);
    }

    private static int rgb(ColorTokens tokens, String name) {
        return tokens.find(name).orElseThrow(() -> new IllegalArgumentException("no colour token " + name)).rgb();
    }
}
