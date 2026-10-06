package io.github.digitalsmile.gwent.tools.atlas.preview;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FaceSampleTest {

    @Test
    void anArmoredUnitShowsPowerArmorAndProvision() {
        var unit = new FaceSample(Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 5, 3, 4,
                Optional.empty());
        assertEquals(List.of("border.bronze", "armor_icon", "armor.3", "provision_icon", "provision_plate.northern_realms",
                "provision.4", "banner.northern_realms", "power.5", "rarity.common"), unit.sprites());
    }

    @Test
    void aSpecialShowsItsTrinketAndAStratagemNoProvision() {
        var special = new FaceSample(Faction.SKELLIGE, CardType.SPECIAL, CardColor.GOLD, Rarity.EPIC, 0, 0, 9,
                Optional.empty());
        assertEquals(List.of("border.gold", "provision_icon", "provision_plate.skellige", "provision.9",
                "banner.skellige", "trinket.special", "rarity.epic"), special.sprites());
        var stratagem = new FaceSample(Faction.SCOIATAEL, CardType.STRATAGEM, CardColor.GOLD, Rarity.LEGENDARY, 0, 0, 0,
                Optional.empty());
        assertEquals(List.of("border.gold", "banner.scoiatael", "trinket.stratagem", "rarity.legendary"), stratagem.sprites());
    }

    @Test
    void aLeaderShowsItsIconAndProvisionBonus() {
        var leader = new FaceSample(Faction.NILFGAARD, CardType.LEADER_ABILITY, CardColor.LEADER, Rarity.LEGENDARY, 0, 0, 15,
                Optional.of("200160"));
        assertEquals(List.of("border.leader", "banner.leader.nilfgaard", "ability_icon.200160", "ability_provision_icon",
                "ability_provision.15", "rarity.legendary"), leader.sprites());
    }

    @Test
    void theStandardSamplesCoverEveryType() {
        assertEquals(CardType.values().length, FaceSample.standard(Optional.empty()).stream()
                .map(FaceSample::type).distinct().count());
    }
}
