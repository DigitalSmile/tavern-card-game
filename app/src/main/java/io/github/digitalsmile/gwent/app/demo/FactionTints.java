package io.github.digitalsmile.gwent.app.demo;

import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

/// The art-window tint of each faction on the demo board's cards, which have no face cache
/// ([DemoBoard], ADR 0038): a placeholder colour per faction, not a calibrated token (those come
/// from the reference set).
public final class FactionTints {

    private FactionTints() {
    }

    public static int tint(Faction faction) {
        return switch (faction) {
            case NORTHERN_REALMS -> 0x3A6EA5;
            case NILFGAARD -> 0x4A4632;
            case MONSTERS -> 0x8A2E2E;
            case SKELLIGE -> 0x5E4A8A;
            case SCOIATAEL -> 0x3F7A3A;
            case NEUTRAL -> 0x7A6A55;
        };
    }

    /// The look of `def`'s card: its faction's tint, a gold frame for gold cards and leaders.
    public static CardLook look(CardDef def, int seed) {
        return new CardLook(tint(def.faction()), def.color() != CardColor.BRONZE, seed);
    }
}
