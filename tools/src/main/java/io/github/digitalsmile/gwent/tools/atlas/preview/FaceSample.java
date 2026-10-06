package io.github.digitalsmile.gwent.tools.atlas.preview;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.tools.atlas.catalog.FrameCatalog;
import io.github.digitalsmile.gwent.tools.atlas.catalog.Layer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// A card face to draw from the atlases: the attributes that pick its frame sprites.
///
/// @param abilityIcon the leader ability icon's key suffix (a card id); leaders only
public record FaceSample(Faction faction, CardType type, CardColor color, Rarity rarity,
                         int power, int armor, int provision, Optional<String> abilityIcon) {

    /// The frame sprites of this face, bottom to top, by key; [Layer#ART] is not among them.
    /// Follows gwent.one's stylesheet: units show power, other types a trinket; armor only above
    /// zero; a leader shows its ability icon and provision bonus in place of the provision badge;
    /// a card without a provision cost (a stratagem) shows no provision badge.
    public List<String> sprites() {
        var leader = type == CardType.LEADER_ABILITY;
        var keys = new ArrayList<String>();
        for (var layer : Layer.values()) {
            switch (layer) {
                case ART -> {
                }
                case BORDER -> keys.add("border." + FrameCatalog.key(color));
                case ARMOR_ICON -> {
                    if (armor > 0) {
                        keys.add("armor_icon");
                    }
                }
                case ARMOR -> {
                    if (armor > 0) {
                        keys.add("armor." + armor);
                    }
                }
                case PROVISION_ICON -> {
                    if (!leader && provision > 0) {
                        keys.add("provision_icon");
                    }
                }
                case PROVISION_PLATE -> {
                    if (!leader && provision > 0) {
                        keys.add("provision_plate." + FrameCatalog.key(faction));
                    }
                }
                case PROVISION -> {
                    if (!leader && provision > 0) {
                        keys.add("provision." + provision);
                    }
                }
                case BANNER -> keys.add((leader ? "banner.leader." : "banner.") + FrameCatalog.key(faction));
                case POWER -> {
                    if (type == CardType.UNIT) {
                        keys.add("power." + power);
                    }
                }
                case TRINKET -> {
                    if (type != CardType.UNIT && !leader) {
                        keys.add("trinket." + FrameCatalog.trinketKey(type));
                    }
                }
                case ABILITY_ICON -> abilityIcon.filter(_ -> leader).ifPresent(id -> keys.add("ability_icon." + id));
                case ABILITY_PROVISION_ICON -> {
                    if (leader) {
                        keys.add("ability_provision_icon");
                    }
                }
                case ABILITY_PROVISION -> {
                    if (leader) {
                        keys.add("ability_provision." + provision);
                    }
                }
                case RARITY -> keys.add("rarity." + FrameCatalog.key(rarity));
            }
        }
        return List.copyOf(keys);
    }

    /// One face of every kind the frame set draws, across the factions.
    public static List<FaceSample> standard(Optional<String> abilityIcon) {
        return List.of(
                new FaceSample(Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 5, 3, 4, Optional.empty()),
                new FaceSample(Faction.NILFGAARD, CardType.UNIT, CardColor.GOLD, Rarity.LEGENDARY, 12, 0, 11, Optional.empty()),
                new FaceSample(Faction.MONSTERS, CardType.ARTIFACT, CardColor.BRONZE, Rarity.RARE, 0, 0, 6, Optional.empty()),
                new FaceSample(Faction.SKELLIGE, CardType.SPECIAL, CardColor.GOLD, Rarity.EPIC, 0, 0, 9, Optional.empty()),
                new FaceSample(Faction.SCOIATAEL, CardType.STRATAGEM, CardColor.GOLD, Rarity.LEGENDARY, 0, 0, 0, Optional.empty()),
                new FaceSample(Faction.NEUTRAL, CardType.LEADER_ABILITY, CardColor.LEADER, Rarity.LEGENDARY, 0, 0, 15, abilityIcon));
    }
}
