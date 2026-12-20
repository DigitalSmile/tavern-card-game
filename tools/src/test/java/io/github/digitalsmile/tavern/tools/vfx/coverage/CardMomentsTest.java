package io.github.digitalsmile.tavern.tools.vfx.coverage;

import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.card.Budget;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CardMomentsTest {

    static CardDef def(int id, CardType type, CardColor color) {
        return new CardDef(id, Faction.NORTHERN_REALMS, type, color, Rarity.COMMON, type == CardType.UNIT ? 4 : 0, 0, 5,
                List.of(), Set.of(), id, false, true);
    }

    @Test
    void aCardHasItsDeployAndTheMomentsItsScriptHas() {
        var unit = def(1, CardType.UNIT, CardColor.BRONZE);
        assertEquals(Set.of(CardMoment.DEPLOY), CardMoments.of(unit, Optional.empty()), "unscripted: played");
        var script = CardScript.builder().order(OrderSpec.once(), _ -> {
        }).deathwish(_ -> {
        }).turnEnd(_ -> {
        }).build();
        assertEquals(Set.of(CardMoment.DEPLOY, CardMoment.ORDER, CardMoment.DEATHWISH, CardMoment.TICK),
                CardMoments.of(unit, Optional.of(script)));
        assertEquals(Set.of(CardMoment.DEPLOY, CardMoment.TICK), CardMoments.of(unit,
                Optional.of(CardScript.builder().timer(2, _ -> {
                }).build())), "a Timer ticks");
        assertEquals(Set.of(CardMoment.LEADER), CardMoments.of(def(2, CardType.LEADER_ABILITY, CardColor.LEADER),
                Optional.of(script)), "a leader's ability alone");
    }

    @Test
    void unitsAndArtifactsLandAndOtherCardsResolve() {
        assertEquals(EffectClass.DEPLOY, CardMoments.base(CardMoment.DEPLOY, def(1, CardType.UNIT, CardColor.BRONZE)));
        assertEquals(EffectClass.DEPLOY, CardMoments.base(CardMoment.DEPLOY, def(1, CardType.ARTIFACT, CardColor.GOLD)));
        assertEquals(EffectClass.CAST, CardMoments.base(CardMoment.DEPLOY, def(1, CardType.SPECIAL, CardColor.BRONZE)));
        assertEquals(EffectClass.LEADER, CardMoments.base(CardMoment.LEADER, def(1, CardType.LEADER_ABILITY, CardColor.LEADER)));
        assertEquals(Budget.BRONZE, CardMoments.budget(def(1, CardType.UNIT, CardColor.BRONZE)));
        assertEquals(Budget.GOLD, CardMoments.budget(def(1, CardType.SPECIAL, CardColor.GOLD)));
        assertEquals(Budget.LEADER, CardMoments.budget(def(1, CardType.LEADER_ABILITY, CardColor.LEADER)));
    }
}
