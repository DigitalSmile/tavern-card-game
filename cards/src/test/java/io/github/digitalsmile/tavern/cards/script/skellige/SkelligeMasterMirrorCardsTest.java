package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.HARALD_WARMONGER;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Master Mirror set's Skellige cards (slice 3d). Ids: player 0's cards in the order added, then player 1's,
/// then the four command-zone cards; created cards follow.
@Tag("data")
class SkelligeMasterMirrorCardsTest {

    @Test
    void bloodEaglePlaysACheapWarriorOrAnyWarriorOnADeathblow() {
        // p0: 0 eagle, 1, deck 2 invader (4), 3 skjordal (9) | p1: 4 (10) melee, 5 (2) melee, 6
        var given = Given.state().hand(0, card(BLOOD_EAGLE), unit(1, 1))
                .deck(0, card(TUIRSEACH_INVADER), card(SKJORDAL_DRUMMOND)).melee(1, unit(4, 10), unit(5, 2))
                .hand(1, unit(6, 1));
        var survived = given.build();
        special(survived, 0);
        choose(survived, 4);
        assertEquals(8, survived.power(4));
        assertEquals(List.of(2), options(survived), "7 provisions or less");
        choose(survived, 2);
        choose(survived, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, survived.zoneOf(2));

        var killed = given.build();
        special(killed, 0);
        choose(killed, 5);
        assertEquals(List.of(2, 3), options(killed), "Deathblow: any Warrior");
    }

    @Test
    void bloodEagleAlwaysTriggersTheDeathblowWithBloodthirstThree() {
        // p0: 0 eagle, 1, deck 2 invader, 3 skjordal | p1: 4 (10) melee, 5 (5) melee, 6 (5) melee, 7 (5) melee, 8
        var state = Given.state().hand(0, card(BLOOD_EAGLE), unit(1, 1))
                .deck(0, card(TUIRSEACH_INVADER), card(SKJORDAL_DRUMMOND))
                .melee(1, unit(4, 10), unit(5, 5), unit(6, 5), unit(7, 5)).hand(1, unit(8, 1)).build();
        for (int id = 5; id <= 7; id++) {
            state.setPower(id, 4);
        }
        special(state, 0);
        choose(state, 4);
        assertEquals(List.of(2, 3), options(state));
    }

    @Test
    void anOffFactionCardBreaksDevotionAsANeutralOneDoes() {
        // round 2: p0 (Skellige): 0 (5) melee, 1 skjordal, 2 (Nilfgaard, Off-faction) | p1: 3 (ADR 0180)
        var offFaction = Given.state().home(0, Faction.SKELLIGE).round(2, 0).roundWins(0, 1).melee(0, unit(0, 5))
                .hand(0, card(SKJORDAL_DRUMMOND), unit(2, 1, Faction.NILFGAARD, CardColor.BRONZE, 4))
                .hand(1, unit(3, 1)).build();
        toRoundThree(offFaction);
        assertEquals(card(SKJORDAL_DRUMMOND).power(), offFaction.basePower(1), "no Devotion, no Veteran");
    }

    @Test
    void warOfClansRaisesAFourCostWarriorOnADeathblowOrWithDevotion() {
        // p0: 0 war, 1 (Neutral), graveyard 2 invader (4), 3 raiders (5) | p1: 4 (10) melee, 5 (2) melee, 6
        var neutral = Given.state().home(0, Faction.SKELLIGE).hand(0, card(WAR_OF_CLANS), unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .graveyard(0, card(TUIRSEACH_INVADER), card(AN_CRAITE_RAIDERS)).melee(1, unit(4, 10), unit(5, 2))
                .hand(1, unit(6, 1));
        var survived = neutral.build();
        special(survived, 0);
        choose(survived, 4);
        assertEquals(8, survived.power(4));
        assertTrue(survived.pendingChoice().isEmpty(), "no Deathblow, no Devotion");

        var killed = neutral.build();
        special(killed, 0);
        choose(killed, 5);
        assertEquals(List.of(2), options(killed));
        choose(killed, 2);
        choose(killed, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, killed.zoneOf(2));
        assertTrue(killed.hasStatus(2, Status.DOOMED));

        // p0 without Neutral cards: 0 war, 1, graveyard 2 invader, 3 raiders | p1: 4 (10) melee, 5 (2) melee, 6
        var devoted = Given.state().home(0, Faction.SKELLIGE).hand(0, card(WAR_OF_CLANS), unit(1, 1))
                .graveyard(0, card(TUIRSEACH_INVADER), card(AN_CRAITE_RAIDERS)).melee(1, unit(4, 10), unit(5, 2))
                .hand(1, unit(6, 1)).build();
        special(devoted, 0);
        choose(devoted, 4);
        assertEquals(List.of(2), options(devoted), "Devotion: always");
    }

    @Test
    void tuirseachInvaderIsVeiledAndAVeteran() {
        // round 2, which player 0 wins: p0: 0 (5) melee, 1 invader | p1: 2
        var state = Given.state().round(2, 0).roundWins(0, 1).melee(0, unit(0, 5)).hand(0, card(TUIRSEACH_INVADER))
                .hand(1, unit(2, 1)).build();
        int power = card(TUIRSEACH_INVADER).power();
        toRoundThree(state);
        assertEquals(power + 1, state.basePower(1), "Veteran in round 3");
        play(state, 1, Row.MELEE);
        assertTrue(state.hasStatus(1, Status.VEIL));
    }

    @Test
    void anCraiteRaidersGainZealWithBloodthirstThreeAndOrderTwoDamage() {
        // p0: 0 raiders, 1 | p1: 2 (5) melee, 3 (5) melee, 4 (5) melee, 5
        var given = Given.state().hand(0, card(AN_CRAITE_RAIDERS), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1));
        var calm = given.build();
        play(calm, 0, Row.MELEE);
        assertFalse(calm.hasStatus(0, Status.ZEAL));

        var thirsty = given.build();
        for (int id = 2; id <= 4; id++) {
            thirsty.setPower(id, 4);
        }
        play(thirsty, 0, Row.MELEE);
        assertTrue(thirsty.hasStatus(0, Status.ZEAL));
        assertTrue(canUseOrder(thirsty, 0));
        order(thirsty, 0);
        choose(thirsty, 2);
        assertEquals(2, thirsty.power(2));
    }

    @Test
    void drummondVillagerBleedsTheUnitToTheRightThenAnEnemy() {
        // p0: 0 (5) melee, 1 villager, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, unit(0, 5)).hand(0, card(DRUMMOND_VILLAGER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 0));
        choose(state, 3);
        assertEquals(-4, state.vitality(3));
        assertEquals(List.of(-3, 4), List.of(state.vitality(0), state.power(0)), "4 turns, one ticked at the turn end");
    }

    @Test
    void drummondBerserkerWoundsItselfAndAnEnemyThenTurnsIntoABear() {
        // p0: 0 berserker melee, 1, 2 | p1: 3 (5) melee, 4, 5
        var state = Given.state().melee(0, card(DRUMMOND_BERSERKER)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        int power = card(DRUMMOND_BERSERKER).power();
        play(state, 1, Row.RANGED);
        assertEquals(List.of(power - 1, 4), List.of(state.power(0), state.power(3)));
        state.setPower(0, 4);
        play(state, 4, Row.RANGED);
        play(state, 2, Row.RANGED);
        assertEquals(BEAR_ABOMINATION, state.def(0).id(), "Berserk 3");
        assertEquals(3, state.power(3));
    }

    @Test
    void haraldAnCraiteRaisesABronzeWarriorAndWoundsHimself() {
        // p0: 0 harald, 1, graveyard 2 invader, 3 skjordal | p1: 4
        var state = Given.state().hand(0, card(HARALD_AN_CRAITE), unit(1, 1))
                .graveyard(0, card(TUIRSEACH_INVADER), card(SKJORDAL_DRUMMOND)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "bronze only");
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertEquals(card(HARALD_AN_CRAITE).power() - 2, state.power(0));
    }

    @Test
    void haraldAnCraiteEvolvesInHandAtTheRoundStart() {
        // round 2: p0: 0 (5) melee, 1 harald | p1: 2
        var state = Given.state().round(2, 0).roundWins(0, 1).melee(0, unit(0, 5)).hand(0, card(HARALD_AN_CRAITE))
                .hand(1, unit(2, 1)).build();
        toRoundThree(state);
        assertEquals(HARALD_WARMONGER, state.def(1).id());
    }

    @Test
    void tyrggviGivesAnEnemyRupture() {
        // p0: 0 tyrggvi, 1 | p1: 2 (10) melee, 3
        var state = Given.state().hand(0, card(TYRGGVI_TUIRSEACH), unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.RUPTURE));
        play(state, 3, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "10 damage at the end of its owner's turn");
    }

    @Test
    void skjordalDamagesByHisBasePowerAndGrowsWithDevotion() {
        // p0: 0 skjordal, 1 | p1: 2 (20) melee, 3
        var state = Given.state().home(0, Faction.SKELLIGE).hand(0, card(SKJORDAL_DRUMMOND), unit(1, 1)).melee(1, unit(2, 20))
                .hand(1, unit(3, 1)).build();
        state.setBasePower(0, 7);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(13, state.power(2), "base power 7");

        // round 2: p0: 0 (5) melee, 1 skjordal | p1: 2
        var devoted = Given.state().home(0, Faction.SKELLIGE).round(2, 0).roundWins(0, 1).melee(0, unit(0, 5)).hand(0, card(SKJORDAL_DRUMMOND))
                .hand(1, unit(2, 1)).build();
        toRoundThree(devoted);
        assertEquals(card(SKJORDAL_DRUMMOND).power() + 1, devoted.basePower(1));

        // round 2: p0: 0 (5) melee, 1 skjordal, 2 (Neutral) | p1: 3
        var neutral = Given.state().home(0, Faction.SKELLIGE).round(2, 0).roundWins(0, 1).melee(0, unit(0, 5))
                .hand(0, card(SKJORDAL_DRUMMOND), unit(2, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .hand(1, unit(3, 1)).build();
        toRoundThree(neutral);
        assertEquals(card(SKJORDAL_DRUMMOND).power(), neutral.basePower(1), "no Devotion, no Veteran");
    }

    @Test
    void herkjaPingsWhileHerOrderIsUnusedAndSplitsThreeOnARow() {
        // p0: 0 herkja melee, 1, 2 | p1: 3 (10) melee, 4, 5
        var state = Given.state().melee(0, card(HERKJA_DRUMMOND)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        play(state, 1, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(9, state.power(3), "the Order is unused");
        play(state, 4, Row.RANGED);
        order(state, 0);
        choose(state, new RowRef(1, Row.MELEE).code());
        assertEquals(6, state.power(3));
        play(state, 2, Row.RANGED);
        assertEquals(6, state.power(3), "used: no more");

        // p0: 0 herkja ranged, 1 | p1: 2
        var ranged = Given.state().ranged(0, card(HERKJA_DRUMMOND)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        ranged.setCharges(0, 1);
        assertFalse(canUseOrder(ranged, 0), "Order (Melee)");
    }

    /// Both players pass round 2, which player 0 wins with a unit on the board: round 3 starts.
    private static void toRoundThree(GameState state) {
        apply(state, new Pass());
        apply(state, new Pass());
        assertEquals(3, state.round());
        assertEquals(Optional.empty(), state.result());
    }
}
