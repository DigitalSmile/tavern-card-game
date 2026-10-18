package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeBasePower;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersCursedToadCards.CARANTHIR_GOLDEN_CHILD;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.KIKIMORE_WORKER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.NATURAL_SELECTION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersUroborosCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Uroboros set (slice 3e). Might: a unit of 10 or more power on each of your rows. Ids:
/// player 0's cards in the order added, then player 1's; a spawned card is the newest instance. Playing a card ends
/// the turn unless an Order is still usable; a turn-end ability is reached by playing a filler.
@Tag("data")
class MonstersUroborosCardsTest {

    private static int power(int cardId) {
        return card(cardId).power();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    @Test
    void hiveMindTurnsTheFirstDroneOfEachTurnIntoTheNextChosenKikimore() {
        // p0: 0 hive mind | p1: 1
        var state = Given.state().hand(0, card(HIVE_MIND)).hand(1, unit(1, 1)).build();
        special(state, 0);
        assertEquals(List.of(KIKIMORE_WORKER, KIKIMORE_STALKER, KIKIMORE_HATCHLING), options(state));
        choose(state, KIKIMORE_HATCHLING);
        assertEquals(List.of(KIKIMORE_WORKER, KIKIMORE_STALKER), options(state), "different ones");
        choose(state, KIKIMORE_WORKER);
        choose(state, KIKIMORE_STALKER);
        assertTrue(state.pendingChoice().isEmpty(), "the pool has three");

        // p0: 0 hatchling, 1 hatchling melee (boosted), 2; graveyard 3 hive mind (hatchling, worker) | p1: 4
        var spawns = Given.state().melee(0, card(KIKIMORE_HATCHLING), card(KIKIMORE_HATCHLING)).hand(0, unit(2, 1))
                .graveyard(0, card(HIVE_MIND)).hand(1, unit(4, 1)).build();
        spawns.setPower(0, 6);
        spawns.setPower(1, 6);
        spawns.setCharges(0, -1);
        spawns.setCharges(1, -1);
        spawns.setCounter(3, 3 | 1 << 2);
        order(spawns, 0);
        int first = spawns.instanceCount() - 1;
        assertEquals(KIKIMORE_HATCHLING, spawns.def(first).id(), "the first chosen");
        order(spawns, 1);
        int second = spawns.instanceCount() - 1;
        assertEquals(DRONE, spawns.def(second).id(), "only the first Drone of the turn");
    }

    @Test
    void acidSpitEatsAnEnemyOnEachSpawnAndSpreadsAtOnePower() {
        // p0: 0 acid spit, 1 hatchling melee, 2 hatchling melee, 3 | p1: 4 (5), 5 (2), 6 (5) melee, 7
        var state = Given.state().hand(0, card(ACID_SPIT)).melee(0, card(KIKIMORE_HATCHLING), card(KIKIMORE_HATCHLING))
                .hand(0, unit(3, 1)).melee(1, unit(4, 5), unit(5, 2), unit(6, 5)).hand(1, unit(7, 1)).build();
        special(state, 0);
        choose(state, 5);
        assertTrue((state.infusions(5) & 1 << Infusions.ACID) != 0);
        play(state, 7, Row.RANGED);
        state.setPower(1, 6);
        state.setPower(2, 6);
        state.setCharges(1, -1);
        state.setCharges(2, -1);
        order(state, 1);
        assertEquals(1, state.power(5), "a Spawn on your side");
        assertTrue((state.infusions(4) & 1 << Infusions.ACID) != 0, "spread at 1 power");
        assertTrue((state.infusions(6) & 1 << Infusions.ACID) != 0);
        order(state, 2);
        assertEquals(1, state.power(5), "not above 1 power");
        assertEquals(List.of(4, 4), List.of(state.power(4), state.power(6)));
    }

    @Test
    void kikimoreStalkerPreysOnSmallerUnitsAndChargesOnInsectoidSpawns() {
        // p0: 0 stalker melee, 1 drone melee, 2 hatchling melee (boosted), 3 | p1: 4 (2), 5 (5) melee, 6
        var state = Given.state().melee(0, card(KIKIMORE_STALKER), card(DRONE), card(KIKIMORE_HATCHLING))
                .hand(0, unit(3, 1)).melee(1, unit(4, 2), unit(5, 5)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        state.setPower(2, 6);
        state.setCharges(2, -1);
        order(state, 0);
        assertEquals(List.of(4, 1), options(state), "lower power than its 3");
        choose(state, 4);
        assertEquals(1, state.power(4));
        assertFalse(canUseOrder(state, 0));
        order(state, 2);
        assertEquals(1, state.charges(0), "a Drone is an Insectoid");
        order(state, 0);
        choose(state, 1);
        assertEquals(power(KIKIMORE_STALKER) + power(DRONE), state.power(0), "the Drone Consumed");
    }

    @Test
    void kikimoreHatchlingSpendsABoostOnADroneAndGrowsOnOrganicCards() {
        // p0: 0 hatchling melee, 1 natural selection | p1: 2 (9) melee, 3
        var state = Given.state().melee(0, card(KIKIMORE_HATCHLING)).hand(0, card(NATURAL_SELECTION))
                .melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        assertFalse(canUseOrder(state, 0), "no boost to remove");
        special(state, 1);
        choose(state, 2);
        assertEquals(power(KIKIMORE_HATCHLING) + 1, state.power(0), "Natural Selection is Organic");
        order(state, 0);
        assertEquals(power(KIKIMORE_HATCHLING), state.power(0));
        assertEquals(DRONE, state.def(state.instanceCount() - 1).id());
        assertEquals(Zone.MELEE, state.zoneOf(state.instanceCount() - 1));
    }

    @Test
    void kingChrumCountsTheOgroidsAndGainsResilienceWithMight() {
        // p0: deck 0 chrum, 1 ogre warrior, 2 cyclops, 3 | p1: 4
        var start = Given.state().deck(0, card(KING_CHRUM), card(OGRE_WARRIOR), card(ENRAGED_CYCLOPS), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        var out = new ArrayList<Effect>();
        REGISTRY.find(KING_CHRUM).orElseThrow().gameStart().orElseThrow()
                .run(new EffectContext(start, 0, 0, Zone.DECK, out));
        assertEquals(List.of(new ChangeBasePower(0, 0, 3 - power(KING_CHRUM))), out, "three Ogroids");

        // p0: 0 chrum, 1, 2 (10) melee, 3 (12) ranged | p1: 4
        var might = Given.state().hand(0, card(KING_CHRUM), unit(3, 1)).melee(0, unit(1, 10)).ranged(0, unit(2, 12))
                .hand(1, unit(4, 1)).build();
        play(might, 0, Row.MELEE);
        assertTrue(might.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void tugoBoostsTheLowestUnitOrWithMightAllOfThem() {
        // p0: 0 tugo melee, 1 (2), 2 (2) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(TUGO_THE_ELDER)).ranged(0, unit(1, 2), unit(2, 2)).hand(0, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 3, Row.MELEE);
        assertEquals(List.of(3, 2), List.of(state.power(1), state.power(2)), "one of the tied");

        // p0: 0 tugo melee, 1 (2), 2 (2), 3 (10) ranged, 4 (10) | p1: 5
        var might = Given.state().melee(0, card(TUGO_THE_ELDER)).ranged(0, unit(1, 2), unit(2, 2), unit(3, 10))
                .hand(0, unit(4, 10)).hand(1, unit(5, 1)).build();
        play(might, 4, Row.MELEE);
        assertEquals(List.of(3, 3), List.of(might.power(1), might.power(2)), "Might: all of them");
    }

    @Test
    void lordRiptideClashesOnTheMeleeRowAndArmorsUpInHandWithMight() {
        // p0: 0 riptide, 1 | p1: 2 (7), 3 (3) melee, 4
        var state = Given.state().hand(0, card(LORD_RIPTIDE), unit(1, 1)).melee(1, unit(2, 7), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(0, state.armor(0));
        assertEquals(power(LORD_RIPTIDE) - (7 - 2), state.power(0), "the armor took 2");

        // p0: 0 riptide, 1, 2 (10) melee, 3 (10) ranged | p1: 4
        var hand = Given.state().hand(0, card(LORD_RIPTIDE), unit(1, 1)).melee(0, unit(2, 10)).ranged(0, unit(3, 10))
                .hand(1, unit(4, 1)).build();
        play(hand, 1, Row.MELEE);
        assertEquals(card(LORD_RIPTIDE).armor() + 1, hand.armor(0));
    }

    @Test
    void girdleBoostsByTenAndComesBackForAnOgroidWithMight() {
        // p0: 0 girdle, 1 ogre warrior, 2 (10) melee, 3 (10) ranged | p1: 4, 5
        var state = Given.state().hand(0, card(GIRDLE_OF_GIANT_STRENGTH), card(OGRE_WARRIOR)).melee(0, unit(2, 10))
                .ranged(0, unit(3, 10)).hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(20, state.power(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.RANGED);
        choose(state, 3);
        assertEquals(20, state.power(3), "played again");
        assertEquals(Zone.BANISHED, state.zoneOf(0), "Doomed");
    }

    @Test
    void ogreWarriorGrowsForEachMightyAlly() {
        // p0: 0 ogre, 1 (10), 2 (9) melee, 3 (11) ranged | p1: 4
        var state = Given.state().hand(0, card(OGRE_WARRIOR)).melee(0, unit(1, 10), unit(2, 9)).ranged(0, unit(3, 11))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(power(OGRE_WARRIOR) + 4, state.power(0));
    }

    @Test
    void enragedCyclopsShortensItsTimerForOgroidsInHandAndRisesToTen() {
        // p0: 0 cyclops, 1 ogre, 2 ogre, 3 | p1: 4
        var state = Given.state().hand(0, card(ENRAGED_CYCLOPS), card(OGRE_WARRIOR), card(OGRE_WARRIOR), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(7 - 2 - 1, state.timer(0), "two Ogroids, then the turn's end");

        // p0: 0 cyclops melee (timer 1), 1 | p1: 2
        var timer = Given.state().melee(0, card(ENRAGED_CYCLOPS)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        timer.setTimer(0, 1);
        play(timer, 1, Row.MELEE);
        assertEquals(List.of(10, 10), List.of(timer.basePower(0), timer.power(0)));
    }

    @Test
    void laraDorrenHurtsHerselfOnTheFrostAndPaysTheSideFacingHer() {
        // p0: 0 lara, 1, 2 (4) melee | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(LARA_DORREN), unit(2, 1)).melee(0, unit(1, 4)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        play(state, 0, Row.RANGED);
        assertEquals(1, state.sideOf(0), "Disloyal");
        assertEquals(power(LARA_DORREN) - 2, state.power(0), "2 turns of Frost on the rows facing her player");

        // p0: 0 lara, 1, 2 (4) melee | p1: 3 (5) melee, 4
        var dies = Given.state().hand(0, card(LARA_DORREN), unit(2, 1)).melee(0, unit(1, 4)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        dies.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        dies.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 1);
        play(dies, 0, Row.RANGED);
        assertEquals(Zone.GRAVEYARD, dies.zoneOf(0), "3 turns of Frost: 3 damage");
        assertEquals(0, dies.sideOf(0), "her owner's graveyard");
        assertEquals(4 + 2, dies.power(2), "her Deathwish boosts the side facing hers");
        assertEquals(5 - 2, dies.power(3), "the Frost only");
    }

    @Test
    void laraDorrenIsReplayedByTheOpponentForTheirGoldWildHunt() {
        // p0: 0, graveyard 1 lara | p1: 2 caranthir, 3
        var state = Given.state().hand(0, unit(0, 1)).graveyard(0, card(LARA_DORREN))
                .hand(1, card(CARANTHIR_GOLDEN_CHILD), unit(3, 1)).turnOf(1).build();
        play(state, 2, Row.MELEE);
        assertEquals(1, state.pendingChoice().orElseThrow().player());
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
        assertEquals(0, state.sideOf(1), "Disloyal for them: on your side");
        assertTrue(state.hasStatus(1, Status.DOOMED));
    }

    @Test
    void vereenaBleedsAnEnemyThatCanNoLongerBeBoosted() {
        // p0: 0 vereena, 1 | p1: 2 (5) melee, 3 girdle
        var state = Given.state().hand(0, card(VEREENA), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, card(GIRDLE_OF_GIANT_STRENGTH)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(-4, state.vitality(2));
        special(state, 3);
        choose(state, 2);
        assertEquals(5 - 1, state.power(2), "no boost, then a turn of Bleeding");

        // p0: 0 vereena melee, 1 (3) melee, 2 girdle | p1: 3
        var own = Given.state().melee(0, card(VEREENA), unit(1, 3)).hand(0, card(GIRDLE_OF_GIANT_STRENGTH))
                .hand(1, unit(3, 1)).build();
        own.setVitality(1, -2);
        special(own, 2);
        choose(own, 1);
        assertEquals(3 + 10 - 1, own.power(1), "an allied Bleeding unit can be boosted");
    }
}
