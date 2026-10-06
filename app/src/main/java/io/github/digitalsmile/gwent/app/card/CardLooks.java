package io.github.digitalsmile.gwent.app.card;

import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/// The procedural face of a card until the face cache exists (ADR 0043): its faction's colour token
/// (`northern-realms`, `nilfgaard`, … in `colors.json`, ADR 0042) as the art window's tint, a gold
/// frame for gold cards and leaders.
public final class CardLooks {

    private final Map<Faction, Integer> tints;

    public CardLooks(Map<Faction, Integer> tints) {
        for (var faction : Faction.values()) {
            if (!tints.containsKey(faction)) {
                throw new IllegalArgumentException("no tint for " + faction);
            }
        }
        this.tints = Map.copyOf(tints);
    }

    /// The faction tokens of `tokens`.
    public static CardLooks of(ColorTokens tokens) {
        var tints = new EnumMap<Faction, Integer>(Faction.class);
        for (var faction : Faction.values()) {
            var name = token(faction);
            tints.put(faction, tokens.find(name).orElseThrow(() -> new IllegalArgumentException("no colour token " + name)).rgb());
        }
        return new CardLooks(tints);
    }

    /// The faction tokens the game ships with.
    public static CardLooks standard() {
        return of(ColorTokens.bundled());
    }

    /// The colour token of a faction: its name in lower case, `-` for `_`.
    public static String token(Faction faction) {
        return faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public int tint(Faction faction) {
        return tints.get(faction);
    }

    /// The look of `def`'s card; `seed` varies the art window's pattern.
    public CardLook look(CardDef def, int seed) {
        return new CardLook(tint(def.faction()), def.color() != CardColor.BRONZE, seed);
    }
}
