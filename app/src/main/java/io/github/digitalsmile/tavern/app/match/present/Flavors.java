package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.rules.card.Faction;

/// The faction defaults of design system 6.1 (ADR 0063): the flavor a card's effects are drawn in
/// until it has an entry of its own (design system 6.5).
public final class Flavors {

    private Flavors() {
    }

    /// Northern Realms physical, Nilfgaard arcane, Monsters blood, Skellige frost, Scoia'tael
    /// nature; Neutral physical.
    public static Flavor of(Faction faction) {
        return switch (faction) {
            case NORTHERN_REALMS, NEUTRAL -> Flavor.PHYSICAL;
            case NILFGAARD -> Flavor.ARCANE;
            case MONSTERS -> Flavor.BLOOD;
            case SKELLIGE -> Flavor.FROST;
            case SCOIATAEL -> Flavor.NATURE;
        };
    }
}
