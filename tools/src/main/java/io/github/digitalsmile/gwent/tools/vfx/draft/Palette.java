package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.vfx.Flavor;
import io.github.digitalsmile.gwent.rules.card.Faction;

/// A faction's colours for a drafted effect (ADR 0140): its default flavor's (design system 6.1, the
/// same faction defaults as `app.match.present.Flavors`, which `:tools` cannot see).
///
/// @param flavor the faction's default flavor
/// @param spark  its bright colour: sparks, rings, motes
/// @param glow   its soft colour: a glow on the card, a light
public record Palette(Flavor flavor, Vec3 spark, Vec3 glow) {

    /// Northern Realms physical, Nilfgaard arcane, Monsters blood, Skellige frost, Scoia'tael nature;
    /// Neutral physical.
    public static Palette of(Faction faction) {
        var flavor = switch (faction) {
            case NORTHERN_REALMS, NEUTRAL -> Flavor.PHYSICAL;
            case NILFGAARD -> Flavor.ARCANE;
            case MONSTERS -> Flavor.BLOOD;
            case SKELLIGE -> Flavor.FROST;
            case SCOIATAEL -> Flavor.NATURE;
        };
        return new Palette(flavor, flavor.spark(), flavor.glow());
    }
}
