package io.github.digitalsmile.gwent.app.card;

import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.card.face.FaceKey;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/// How the cards look (ADR 0043, ADR 0049): the procedural face, its faction's colour token
/// (`northern-realms`, `nilfgaard`, … in `colors.json`, ADR 0042) as the art window's tint and a gold
/// frame for gold cards and leaders; and, once [#faces] names the artwork style, the keys of the
/// composed front (the art in its frame) and of the faction's back. The simple style composes nothing
/// (ADR 0053: names show over the hovered card, not on the face).
public final class CardLooks {

    private final Map<Faction, Integer> tints;
    private final Optional<Faces> faces;

    /// Which composed faces the looks name.
    private record Faces(CardStyle style) {
    }

    public CardLooks(Map<Faction, Integer> tints) {
        this(tints, Optional.empty());
    }

    private CardLooks(Map<Faction, Integer> tints, Optional<Faces> faces) {
        for (var faction : Faction.values()) {
            if (!tints.containsKey(faction)) {
                throw new IllegalArgumentException("no tint for " + faction);
            }
        }
        this.tints = Map.copyOf(tints);
        this.faces = faces;
    }

    /// These looks with the faces of `style`.
    public CardLooks faces(CardStyle style) {
        return new CardLooks(tints, Optional.of(new Faces(style)));
    }

    /// The style of the composed faces, if the looks name any.
    public Optional<CardStyle> style() {
        return faces.map(Faces::style);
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
        long face = faces.filter(chosen -> chosen.style() == CardStyle.ARTWORK)
                .map(chosen -> FaceKey.front(def.id(), chosen.style()).code())
                .orElse(CardLook.NO_FACE);
        return new CardLook(tint(def.faction()), def.color() != CardColor.BRONZE, seed, face, CardLook.NO_FACE);
    }

    /// The look of a face-down card of `faction`: its back, composed in the artwork style.
    public CardLook back(Faction faction) {
        long back = faces.filter(chosen -> chosen.style() == CardStyle.ARTWORK)
                .map(chosen -> FaceKey.back(faction, chosen.style()).code())
                .orElse(CardLook.NO_FACE);
        return new CardLook(0x000000, false, 0, CardLook.NO_FACE, back);
    }
}
