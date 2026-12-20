package io.github.digitalsmile.tavern.faces.atlas;

import java.util.Locale;

/// The layers of a card face, bottom to top, as the card database stacks its `card_asset-*` elements
/// (the order is the same on every card page of the dump). A face uses a subset: a unit has no
/// trinket, a special no power, a leader ability its own icon and provision badge.
public enum Layer {
    /// The card's art or premium frame; not in an atlas.
    ART,
    BORDER,
    ARMOR_ICON,
    ARMOR,
    PROVISION_ICON,
    PROVISION_PLATE,
    PROVISION,
    BANNER,
    POWER,
    TRINKET,
    ABILITY_ICON,
    ABILITY_PROVISION_ICON,
    ABILITY_PROVISION,
    RARITY;

    /// Name in the manifest.
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
