package io.github.digitalsmile.tavern.app.lab;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.card.Budget;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LabSubjectTest {

    @Test
    void aSubjectIsCuedAsTheGameCuesIt() {
        var unit = new LabSubject(TestCards.unit(500, 4), "U", CardMoment.DEPLOY);
        assertEquals(EffectClass.DEPLOY, unit.kind(), "a unit lands");
        assertEquals(Flavor.PHYSICAL, unit.flavor(), "Northern Realms");
        assertEquals(Budget.BRONZE, unit.budget());
        assertEquals(500, unit.cue(3).card());
        assertEquals(3, unit.cue(3).key());
        var special = new LabSubject(TestCards.card(501, Faction.NILFGAARD, CardType.SPECIAL, CardColor.GOLD, 0, 9), "S",
                CardMoment.DEPLOY);
        assertEquals(EffectClass.CAST, special.kind(), "a special resolves");
        assertEquals(Flavor.ARCANE, special.flavor());
        assertEquals(Budget.GOLD, special.budget());
        var leader = new LabSubject(TestCards.LEADER, "L", CardMoment.LEADER);
        assertEquals(EffectClass.LEADER, leader.kind());
        assertEquals(Budget.LEADER, leader.budget());
        assertEquals(EffectClass.TICK, new LabSubject(TestCards.unit(500, 4), "U", CardMoment.TICK).kind());
        assertEquals(EffectClass.DEATHWISH, new LabSubject(TestCards.unit(500, 4), "U", CardMoment.DEATHWISH).kind());
        assertEquals(EffectClass.ORDER, new LabSubject(TestCards.unit(500, 4), "U", CardMoment.ORDER).kind());
        assertEquals(EffectClass.DEPLOY, unit.effect(CardEffects.NONE, 1).kind());
    }

    @Test
    void theBoardHoldsTheSubjectAmongPlainCards() {
        var look = new CardLook(0x203040, true, 1);
        var cards = LabBoard.cards(look, 77, CardMoment.ORDER);
        var keys = new HashSet<Integer>();
        cards.forEach(card -> assertTrue(keys.add(card.key()), "unique keys"));
        var subject = cards.stream().filter(card -> card.key() == LabBoard.SUBJECT).findFirst().orElseThrow();
        assertEquals(Placement.in(Lane.PLAYER_MELEE), subject.placement());
        assertEquals(77, subject.card());
        assertEquals(look, subject.look());
        var leader = LabBoard.cards(look, 77, CardMoment.LEADER).stream().filter(card -> card.key() == LabBoard.SUBJECT)
                .findFirst().orElseThrow();
        assertEquals(Placement.at(BoardLayout.leader(true)), leader.placement(), "a leader in its slot");
    }
}
