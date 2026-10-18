package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.GiveStatus;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersCursedToadCards.*;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.ENDREGA_EGGS;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.NATURAL_SELECTION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersMasterMirrorCards.RED_RIDERS;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersMasterMirrorCards.WILD_HUNT_BRUISER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.CALL_OF_THE_DEPTHS;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DAGON_RISEN;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RED_RIDERS_PRECISION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersUroborosCards.KIKIMORE_STALKER;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Cursed Toad set, Dagon: Risen and Call of the Depths (slice 3e). Ids: player 0's cards in
/// the order added, then player 1's; a spawned card is the newest instance. Playing a card ends the turn, so a turn-end
/// ability is reached by playing a filler, and the next player's turn start ticks the row effects on their rows.
@Tag("data")
class MonstersCursedToadCardsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();
    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();

    private static int power(int cardId) {
        return card(cardId).power();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    @Test
    void theManorsPrologueSpawnsABoostedDamselAndItsChapterTwoPlaysFromTheDeck() {
        // p0: 0 manor, 1 damsel, 2 damsel; deck 3 (7), 4 (9, Neutral), 5 (8, gold) | p1: 6, 7, 8
        var state = Given.state().hand(0, card(THE_MANORS_DARK_SECRET), card(CURSED_DAMSEL), card(CURSED_DAMSEL))
                .deck(0, unit(3, 7), unit(4, 9, Faction.NEUTRAL, CardColor.BRONZE, 4), unit(5, 8, Faction.NORTHERN_REALMS,
                        CardColor.GOLD, 9))
                .hand(1, unit(6, 1), unit(7, 1), unit(8, 1)).build();
        play(state, 0, Row.MELEE);
        int damsel = instancesOf(state, CURSED_DAMSEL).getLast();
        assertEquals(Zone.MELEE, state.zoneOf(damsel));
        assertEquals(power(CURSED_DAMSEL) + 2, state.power(damsel));
        assertEquals(0, state.counter(0));
        play(state, 6, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(1, state.counter(0), "a Thrive unit: Chapter 1");
        apply(state, new EndTurn());
        play(state, 7, Row.MELEE);
        play(state, 2, Row.RANGED);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(3), "the highest-power bronze non-Neutral unit of the deck");
        assertEquals(Zone.DECK, state.zoneOf(4));
        assertEquals(Zone.BANISHED, state.zoneOf(0), "the story is over");
    }

    @Test
    void theManorsChapterOneBoostsAPlayFirstWhenItWouldTriggerNoThrive() {
        // p0: 0 damsel melee (3), 1 manor ranged (chapter 1), 2 (2), 3 (5), 4 | p1: 5, 6
        var state = Given.state().melee(0, card(CURSED_DAMSEL)).ranged(0, card(THE_MANORS_DARK_SECRET))
                .hand(0, unit(2, 2), unit(3, 5), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setPower(0, 3);
        state.setCounter(1, 1);
        play(state, 2, Row.MELEE);
        assertEquals(4, state.power(2), "2 would not trigger the Damsel: boosted first");
        assertEquals(3 + 1, state.power(0), "then 4 triggers her, though she stands before the Manor");
        play(state, 5, Row.MELEE);
        play(state, 3, Row.MELEE);
        assertEquals(5, state.power(3), "5 triggers her anyway");
        assertEquals(4 + 1, state.power(0));
    }

    @Test
    void sirScratchALotGrowsWithEachReplayAndKeepsHisImmunity() {
        // p0: 0 scratch melee, 1 | p1: 2
        var state = Given.state().melee(0, card(SIR_SCRATCH_A_LOT)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.addStatus(0, Status.IMMUNITY);
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(0), "replayed");
        assertEquals(power(SIR_SCRATCH_A_LOT) + 2, state.power(0));
        assertTrue(state.hasStatus(0, Status.IMMUNITY));
        assertEquals(1, state.counter(0));

        var start = new ArrayList<Effect>();
        REGISTRY.find(SIR_SCRATCH_A_LOT).orElseThrow().gameStart().orElseThrow()
                .run(new EffectContext(state, 0, 0, Zone.DECK, start));
        assertEquals(List.of(new GiveStatus(0, 0, Status.IMMUNITY)), start, "at the start of the game");
    }

    @Test
    void sirScratchALotLetsEnemyPlaysTriggerThrive() {
        for (boolean scratch : new boolean[]{true, false}) {
            // p0: 0 damsel melee, 1 scratch or (1) melee, 2 | p1: 3 (6)
            var state = Given.state().melee(0, card(CURSED_DAMSEL), scratch ? card(SIR_SCRATCH_A_LOT) : unit(1, 1))
                    .hand(0, unit(2, 1)).hand(1, unit(3, 6)).turnOf(1).build();
            play(state, 3, Row.MELEE);
            assertEquals(power(CURSED_DAMSEL) + (scratch ? 1 : 0), state.power(0), "scratch: " + scratch);
        }
    }

    @Test
    void cursedDamselHalvesItselfToDestroyAnEnemyUpToThePowerRemoved() {
        // p0: 0 damsel melee (9), 1 | p1: 2 (5), 3 (6) melee, 4
        var state = Given.state().melee(0, card(CURSED_DAMSEL)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 6)).hand(1, unit(4, 1)).build();
        state.setPower(0, 9);
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(4, state.power(0), "half of 9, rounded down");
        assertEquals(List.of(2), options(state), "5 removed");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void orchardMantrapConsumesThenTriggersThriveAgainOrInfusesThrive() {
        // p0: 0 damsel melee, 1 (5) melee, 2 mantrap, 3 | p1: 4
        var melee = Given.state().melee(0, card(CURSED_DAMSEL), unit(1, 5)).hand(0, card(ORCHARD_MANTRAP), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(melee, 2, Row.MELEE);
        assertEquals(power(CURSED_DAMSEL), melee.power(0), "3 is no more than 4");
        choose(melee, 1);
        assertEquals(power(ORCHARD_MANTRAP) + 5, melee.power(2));
        assertEquals(power(CURSED_DAMSEL) + 1, melee.power(0), "8 triggers her the additional time");

        // p0: 0 (1), 1 (2), 2 (3) melee, 3 mantrap | p1: 4
        var ranged = Given.state().melee(0, unit(0, 1), unit(1, 2), unit(2, 3)).hand(0, card(ORCHARD_MANTRAP))
                .hand(1, unit(4, 1)).build();
        play(ranged, 3, Row.RANGED);
        choose(ranged, 0);
        choose(ranged, 2);
        assertTrue((ranged.infusions(0) & 1 << Infusions.THRIVE) != 0);
        assertTrue((ranged.infusions(2) & 1 << Infusions.THRIVE) != 0);
        assertEquals(0, ranged.infusions(1));
    }

    @Test
    void necromancersTomeTriggersADeathwishAndRaisesCopiesOfBronzesPlayed() {
        // p0: 0 tome melee, 1 eggs melee, 2 damsel; graveyard 3 damsel | p1: 4
        var state = Given.state().melee(0, card(NECROMANCERS_TOME), card(ENDREGA_EGGS)).hand(0, card(CURSED_DAMSEL))
                .graveyard(0, card(CURSED_DAMSEL)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(3, instancesOf(state, DRONE).size(), "the Eggs' Deathwish, the Eggs still there");
        assertEquals(Zone.MELEE, state.zoneOf(1));
        play(state, 2, Row.RANGED);
        assertEquals(Zone.RANGED, state.zoneOf(3), "its copy Summoned to the same row");
        assertTrue(state.hasStatus(3, Status.DOOMED));
    }

    @Test
    void giantToadComesBackForADeathwishUnitOnTheRangedRow() {
        // p0: 0 eggs, 1 eggs; graveyard 2 toad | p1: 3, 4
        var state = Given.state().hand(0, card(ENDREGA_EGGS), card(ENDREGA_EGGS)).graveyard(0, card(GIANT_TOAD))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "the melee row");
        play(state, 3, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(power(GIANT_TOAD) + power(ENDREGA_EGGS), state.power(2), "it Consumed the Eggs");
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(3, instancesOf(state, DRONE).size(), "the Eggs' Deathwish");

        // p0: 0 toad, 1 (6) melee | p1: 2
        var deploy = Given.state().hand(0, card(GIANT_TOAD)).melee(0, unit(1, 6)).hand(1, unit(2, 1)).build();
        play(deploy, 0, Row.MELEE);
        choose(deploy, 1);
        assertEquals(power(GIANT_TOAD) + 6, deploy.power(0));
    }

    @Test
    void tirNaLiaBoostsByTheWildHuntBronzesAndOrdersRedRidersWithTheLostFrost() {
        // p0: 0 tir na lia, 1 (1) melee; deck 2 red riders, 3 bruiser, 4 bruiser | p1: 5
        var state = Given.state().home(0, Faction.MONSTERS).hand(0, card(TIR_NA_LIA)).melee(0, unit(1, 1))
                .deck(0, card(RED_RIDERS), card(WILD_HUNT_BRUISER), card(WILD_HUNT_BRUISER)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(1 + 2, state.power(1), "two unique bronze Wild Hunt cards");
        assertTrue(state.hasStatus(0, Status.RESILIENCE));

        // p0: 0 tir na lia ranged (2 and 1 lost) | p1: 1 (5) melee, 2 (5) ranged, 3
        var order = Given.state().home(0, Faction.MONSTERS).ranged(0, card(TIR_NA_LIA)).melee(1, unit(1, 5)).ranged(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        order.setCounter(0, 2 << 8 | 1);
        order.setCharges(0, 1);
        order(order, 0);
        assertEquals(Optional.of(RowEffect.FROST), order.rowEffect(1, Row.MELEE));
        assertEquals(List.of(2, 1), List.of(order.rowEffectTurns(1, Row.MELEE), order.rowEffectTurns(1, Row.RANGED)),
                "Devotion: the Frost lost");
        assertTrue(options(order).contains(RED_RIDERS_PRECISION), "Red Riders asks its option");
    }

    @Test
    void tirNaLiaRemembersTheFrostLostAtTheRoundTransitionFromTheHand() {
        // p0: 0 tir na lia, 1, 2 (5) melee | p1: 3 (3) melee, 4 (passed)
        var state = Given.state().hand(0, card(TIR_NA_LIA), unit(1, 1)).melee(0, unit(2, 5)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).passed(1).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 3);
        apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(3 << 8, state.counter(0));
    }

    @Test
    void caranthirGrowsInHandWithTheFrostDamageOfTheLastEnemyTurns() {
        // p0: 0 caranthir, 1, 2 | p1: 3 (6) melee, 4, 5
        var state = Given.state().hand(0, card(CARANTHIR_GOLDEN_CHILD), unit(1, 1), unit(2, 1)).melee(1, unit(3, 6))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 3);
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(3), "Frost at the start of the enemy turn");
        play(state, 4, Row.RANGED);
        assertEquals(power(CARANTHIR_GOLDEN_CHILD) + 2, state.power(0));
        play(state, 2, Row.MELEE);
        play(state, 5, Row.RANGED);
        assertEquals(power(CARANTHIR_GOLDEN_CHILD) + 4, state.power(0), "reset, then 2 and 2");
    }

    @Test
    void aenElleAristocratRenewsFrostAppliedThisTurnAndMovesUnderDominance() {
        // p0: 0 aristocrat melee, 1 precision | p1: 2 (9) melee, 3 (9) ranged, 4
        var state = Given.state().melee(0, card(AEN_ELLE_ARISTOCRAT)).hand(0, card(RED_RIDERS_PRECISION))
                .melee(1, unit(2, 9)).ranged(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 3);
        special(state, 1);
        choose(state, ENEMY_MELEE);
        assertEquals(4 + 1 - 1, state.rowEffectTurns(1, Row.MELEE), "lengthened by 1, then a tick");
        assertEquals(3 - 1, state.rowEffectTurns(1, Row.RANGED), "not applied this turn");

        // p0: 0 aristocrat melee, 1 | p1: 2 (3) melee, 3
        var order = Given.state().melee(0, card(AEN_ELLE_ARISTOCRAT)).hand(0, unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        order.setCharges(0, 1);
        order(order, 0);
        choose(order, 2);
        assertEquals(Zone.RANGED, order.zoneOf(2));

        // p0: 0 aristocrat melee, 1 | p1: 2 (9) melee, 3
        var weak = Given.state().melee(0, card(AEN_ELLE_ARISTOCRAT)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        assertFalse(canUseOrder(weak, 0), "no Dominance");
    }

    @Test
    void aenElleSlaveTraderTakesVitalityFromTheFrostAndMarksAnEnemy() {
        // p0: 0 slave trader, 1 | p1: 2 (3) melee, 3
        var state = Given.state().hand(0, card(AEN_ELLE_SLAVE_TRADER), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        state.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.FROST), 4);
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(power(AEN_ELLE_SLAVE_TRADER) + 1, state.power(0), "Vitality 2, one turn of it");
        assertEquals(1, state.vitality(0));
        play(state, 3, Row.RANGED);
        assertEquals(1, state.power(2), "the Trader has more power: set to 1");
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void dagonInfusesWorshippersSpawnsTheCallAndBoostsDeathwishUnits() {
        // p0: 0 dagon, 1 eggs, 2 (4) melee; deck 3..8 (1) | p1: 9, 10
        var state = Given.state().hand(0, card(DAGON_PROMISED), card(ENDREGA_EGGS)).melee(0, unit(2, 4))
                .deck(0, unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1))
                .hand(1, unit(9, 1), unit(10, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(5, IntStream.rangeClosed(3, 8).filter(id -> (state.infusions(id) & 1 << Infusions.WORSHIP) != 0).count());
        var calls = instancesOf(state, CALL_OF_THE_DEPTHS);
        assertEquals(1, calls.size());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(calls.getFirst()));
        play(state, 9, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(power(ENDREGA_EGGS) + 1, state.power(1), "a Deathwish unit");
        order(state, 0);
        choose(state, 2);
        assertEquals(power(DAGON_PROMISED) + 4, state.power(0), "Consumed");
    }

    @Test
    void dagonEvolvesAfterItsOwnerWinsARound() {
        // p0: 0 dagon, 1, 2 (5) melee | p1: 3 (3) melee, 4 (passed)
        var state = Given.state().hand(0, card(DAGON_PROMISED), unit(1, 1)).melee(0, unit(2, 5)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(DAGON_RISEN, state.def(0).id());
    }

    @Test
    void theFourthWorshipRaisesDagonFromTheCallOfTheDepths() {
        // p0: 0 worshipper (2), 1 (5) melee; graveyard 2 call (3 worships) | p1: 3 natural selection, 4
        var state = Given.state().melee(0, unit(0, 2), unit(1, 5)).graveyard(0, card(CALL_OF_THE_DEPTHS))
                .hand(1, card(NATURAL_SELECTION), unit(4, 1)).turnOf(1).build();
        state.setInfusions(0, 1 << Infusions.WORSHIP);
        state.setCounter(2, 3);
        special(state, 3);
        choose(state, 0);
        assertEquals(5 + 2, state.power(1), "the lowest-power allied unit");
        assertEquals(Zone.BANISHED, state.zoneOf(2));
        var dagon = instancesOf(state, DAGON_PROMISED);
        assertEquals(1, dagon.size());
        assertEquals(Zone.MELEE, state.zoneOf(dagon.getFirst()));

        // p0: 0 worshipper (2), 1 (5) melee; graveyard 2 call | p1: 3 natural selection, 4
        var early = Given.state().melee(0, unit(0, 2), unit(1, 5)).graveyard(0, card(CALL_OF_THE_DEPTHS))
                .hand(1, card(NATURAL_SELECTION), unit(4, 1)).turnOf(1).build();
        early.setInfusions(0, 1 << Infusions.WORSHIP);
        special(early, 3);
        choose(early, 0);
        assertEquals(1, early.counter(2), "one worship");
        assertEquals(Zone.GRAVEYARD, early.zoneOf(2));
    }

    @Test
    void dagonRisenCountsItsTurnsAndTriggersThatManyDeathwishAbilities() {
        // p0: 0 dagon risen melee, 1 (2) melee, 2; graveyard 3 eggs | p1: 4 natural selection, 5 (3), 6 (2), 7 (9) melee
        var state = Given.state().melee(0, card(DAGON_RISEN), unit(1, 2)).hand(0, unit(2, 1))
                .graveyard(0, card(ENDREGA_EGGS)).hand(1, card(NATURAL_SELECTION))
                .melee(1, unit(5, 3), unit(6, 2), unit(7, 9)).build();
        state.setCounter(0, 3);
        state.addStatus(0, Status.DOOMED);
        play(state, 2, Row.RANGED);
        assertEquals(4, state.counter(0), "Counter 5");
        state.setPower(0, 4);
        special(state, 4);
        choose(state, 0);
        assertEquals(Zone.BANISHED, state.zoneOf(0), "Doomed");
        assertEquals(Zone.MELEE, state.zoneOf(3), "1: the Eggs Summoned");
        assertEquals(List.of(3, power(ENDREGA_EGGS) + 1), List.of(state.power(1), state.power(3)), "2: this row");
        assertEquals(Optional.of(RowEffect.STORM), state.rowEffect(1, Row.MELEE), "3");
        assertEquals(List.of(1, 9), List.of(state.power(5), state.power(7)), "4: the two lowest by 2");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(6));
        assertEquals(1, Board.handUnits(state, 0).stream().filter(id -> state.def(id).id() == DAGON_RISEN).count(), "5");
    }

    @Test
    void lilitsOmenSummonsTwoUnitsThatRuptureAtTheEndOfTheTurn() {
        // p0: 0 omen; deck 1 (3), 2 stalker, 3 (4, Neutral), 4 (5) | p1: 5
        var state = Given.state().hand(0, card(LILITS_OMEN))
                .deck(0, unit(1, 3), card(KIKIMORE_STALKER), unit(3, 4, Faction.NEUTRAL, CardColor.BRONZE, 4), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, OWN_MELEE);
        assertEquals(List.of(1, 4), options(state), "non-Neutral, without Veil");
        choose(state, 4);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(List.of(Zone.BANISHED, Zone.BANISHED), List.of(state.zoneOf(1), state.zoneOf(4)),
                "Rupture took their base power, Doomed banished them");
        assertEquals(Zone.DECK, state.zoneOf(2));
    }
}
