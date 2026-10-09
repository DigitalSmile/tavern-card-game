package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntryDrafterTest {

    static CardDef def(CardType type, CardColor color) {
        return new CardDef(7, Faction.MONSTERS, type, color, Rarity.EPIC, type == CardType.UNIT ? 4 : 0, 0, 8,
                List.of(), Set.of(), 7, false, true);
    }

    @Test
    void aLeadersAbilityIsItsOwn() {
        var draft = EntryDrafter.draft(def(CardType.LEADER_ABILITY, CardColor.LEADER), "Blood Scent",
                "Order: Give an enemy unit Bleeding (3). Charges: 3", Set.of(CardMoment.LEADER));
        assertEquals(Map.of(CardMoment.LEADER, Motif.BLEED), draft.own());
        assertEquals(Scale.LEADER, draft.scale());
    }

    @Test
    void aGoldUnitsDeployIsItsOwnAndItsOtherMomentsTheClass() {
        var draft = EntryDrafter.draft(def(CardType.UNIT, CardColor.GOLD), "Arachas Queen",
                "Deploy: Consume an allied unit. Order: Spawn and play Arachas Nest. Deathwish: Spawn a copy.",
                Set.of(CardMoment.DEPLOY, CardMoment.ORDER, CardMoment.DEATHWISH));
        assertEquals(Map.of(CardMoment.DEPLOY, Optional.of(Motif.CONSUME), CardMoment.ORDER, Optional.empty(),
                CardMoment.DEATHWISH, Optional.empty()), draft.moments());
    }

    @Test
    void aGoldUnitWithoutADeployShowsItsOrderThenItsDeathwishThenItsTick() {
        var unit = def(CardType.UNIT, CardColor.GOLD);
        assertEquals(Map.of(CardMoment.ORDER, Motif.MOVE), EntryDrafter.draft(unit, "Malena",
                "Zeal. Order: Move a unit to the other row. Cooldown: 1", Set.of(CardMoment.DEPLOY, CardMoment.ORDER)).own());
        assertEquals(Map.of(CardMoment.DEATHWISH, Motif.DESTROY), EntryDrafter.draft(unit, "Imperial Manticore",
                "Deathwish: Destroy the lowest-power enemy unit.", Set.of(CardMoment.DEPLOY, CardMoment.DEATHWISH)).own());
        assertEquals(Map.of(CardMoment.DEPLOY, Motif.PRESENCE), EntryDrafter.draft(unit, "Cave Troll", "Defender.",
                Set.of(CardMoment.DEPLOY)).own(), "a deploy alone is its signature");
    }

    @Test
    void aBronzeSpecialIsItsOwnAndABronzeUnitTheClass() {
        assertEquals(Map.of(CardMoment.DEPLOY, Motif.SPAWN), EntryDrafter.draft(def(CardType.SPECIAL, CardColor.BRONZE),
                "Arachas Nest", "Spawn 4 Drones on an allied row.", Set.of(CardMoment.DEPLOY)).own());
        var unit = EntryDrafter.draft(def(CardType.UNIT, CardColor.BRONZE), "Slyzard",
                "Order: Consume an allied unit on this row. Cooldown: 1", Set.of(CardMoment.DEPLOY, CardMoment.ORDER));
        assertEquals(Map.of(), unit.own());
        assertEquals(Set.of(CardMoment.DEPLOY, CardMoment.ORDER), unit.moments().keySet());
        assertEquals(Map.of(), EntryDrafter.draft(def(CardType.ARTIFACT, CardColor.BRONZE), "Trap", "Order: Damage a unit by 2.",
                Set.of(CardMoment.DEPLOY, CardMoment.ORDER)).own(), "a bronze artifact too");
    }
}
