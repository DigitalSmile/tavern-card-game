package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersLeaderCards.WHITE_FROST;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.BRIDGE_TROLL;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.GRIFFIN;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.IMPERIAL_MANTICORE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters base set's bronze units beyond the starter deck (the expansion's slice 2).
/// Ids: player 0's cards in the order added, then player 1's; a created card is the newest instance.
/// Playing a card ends the turn, so a turn-end ability is reached by playing a filler. Griffin and
/// Forktail stand in where a death is needed.
@Tag("data")
class MonstersBaseSetBronzesTest {

    @Test
    void fiendLosesBasePowerForEachUnitOpposite() {
        // p0: 0 fiend, 1 | p1: 2 (1), 3 (1), 4 (1) melee, 5
        var state = Given.state().hand(0, card(FIEND), unit(1, 1)).melee(1, unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(8 - 3, 8 - 3), List.of(state.basePower(0), state.power(0)));
        var empty = Given.state().hand(0, card(FIEND), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(empty, 0, Row.RANGED);
        assertEquals(8, empty.power(0));
    }

    @Test
    void nekkerWarriorHurtsItselfAndLearnsThriveWhenNoThriveUnitWouldTrigger() {
        // p0: 0 warrior, 1 (8) | p1: 2 (1), 3
        var state = Given.state().hand(0, card(NEKKER_WARRIOR), unit(1, 8)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(7 - 3, state.power(0));
        assertTrue((state.infusions(0) & 1 << Infusions.THRIVE) != 0);
        play(state, 2, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(4 + 1, state.power(0), "the infused Thrive");
    }

    @Test
    void nekkerWarriorStaysWholeWhenItTriggersAThriveUnit() {
        // p0: 0 warrior, 1 nekker (1) melee, 2 | p1: 3
        var state = Given.state().hand(0, card(NEKKER_WARRIOR)).melee(0, card(MonstersStarterCards.NEKKER))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0));
        assertEquals(0, state.infusions(0));
        assertEquals(2, state.power(1), "the Nekker thrived");
    }

    @Test
    void wildHuntWarriorFreezesTheTargetsRowWithDominance() {
        // p0: 0 warrior, 1 warrior, 2 (9) ranged, 3 | p1: 4 (5) melee, 5 (6) melee, 6 (1) hand; the Frost ticks
        // once at the opponent's turn start, on their tallest unit, and is gone
        var given = Given.state().hand(0, card(WILD_HUNT_WARRIOR), card(WILD_HUNT_WARRIOR)).ranged(0, unit(2, 9))
                .hand(0, unit(3, 1)).melee(1, unit(4, 5), unit(5, 6)).hand(1, unit(6, 1));
        var dominant = given.build();
        play(dominant, 0, Row.MELEE);
        choose(dominant, 4);
        assertEquals(List.of(3, 6 - 2), List.of(dominant.power(4), dominant.power(5)), "the damage, then the Frost");
        assertTrue(dominant.rowEffect(1, Row.MELEE).isEmpty(), "one turn of Frost, spent");

        var weak = given.build();
        weak.setPower(2, 2);
        play(weak, 0, Row.MELEE);
        choose(weak, 4);
        assertEquals(List.of(3, 6), List.of(weak.power(4), weak.power(5)));
        assertTrue(weak.rowEffect(1, Row.MELEE).isEmpty());
    }

    @Test
    void wildHuntRiderSummonsItsCopiesWithDominance() {
        // p0: 0 rider, 1 | deck 2 rider, 3 rider, 4 (2) | p1: 5 (3) melee, 6
        var given = Given.state().hand(0, card(WILD_HUNT_RIDER), unit(1, 1))
                .deck(0, card(WILD_HUNT_RIDER), card(WILD_HUNT_RIDER), unit(4, 2)).melee(1, unit(5, 3)).hand(1, unit(6, 1));
        var dominant = given.build();
        play(dominant, 0, Row.RANGED);
        assertEquals(List.of(0, 2, 3), List.of(dominant.cardAt(0, Zone.RANGED, 0), dominant.cardAt(0, Zone.RANGED, 1),
                dominant.cardAt(0, Zone.RANGED, 2)), "deck order");
        assertEquals(Zone.DECK, dominant.zoneOf(4));

        var weak = given.build();
        weak.setPower(5, 6);
        play(weak, 0, Row.RANGED);
        assertEquals(1, weak.zoneSize(0, Zone.RANGED));
    }

    @Test
    void drownerMovesAnEnemyAcrossAndDamagesIt() {
        // p0: 0 drowner, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(DROWNER), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(3, state.power(2));
    }

    @ParameterizedTest
    @CsvSource({"3, 5", "9, 4"})
    void wildHuntHoundGrowsAtTurnEndWhileDominant(int enemyPower, int houndPower) {
        // p0: 0 hound (4) melee, 1, 2 | p1: 3 (3) melee, 4
        var state = Given.state().melee(0, card(WILD_HUNT_HOUND)).hand(0, unit(1, 1), unit(2, 1)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).build();
        state.setPower(3, enemyPower);
        play(state, 1, Row.MELEE);
        assertEquals(houndPower, state.power(0));
    }

    @Test
    void maerolornTriggersABronzeAlliedDeathwish() {
        // p0: 0 maerolorn, 1 troll melee, 2 manticore melee, 3 (2) ranged, 4 | p1: 5
        var state = Given.state().hand(0, card(MAEROLORN)).melee(0, card(BRIDGE_TROLL), card(IMPERIAL_MANTICORE))
                .ranged(0, unit(3, 2)).hand(0, unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state), "the Manticore is gold");
        choose(state, 1);
        assertEquals(2 + 4, state.power(3));
        assertEquals(Zone.MELEE, state.zoneOf(1), "the troll lives on");
    }

    @Test
    void wildHuntNavigatorBoostsByFrostOppositeOrAllEnemyFrostWithDominance() {
        // p0: 0 navigator, 1 navigator, 2 (4) melee, 3 | p1: 4 (5) melee, 5
        var given = Given.state().hand(0, card(WILD_HUNT_NAVIGATOR), card(WILD_HUNT_NAVIGATOR)).melee(0, unit(2, 4))
                .hand(0, unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1));
        var weak = given.build();
        weak.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 3);
        weak.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        play(weak, 0, Row.RANGED);
        assertEquals(List.of(2), options(weak));
        choose(weak, 2);
        assertEquals(4 + 3, weak.power(2), "the Frost opposite its row");

        var dominant = given.build();
        dominant.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 3);
        dominant.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        dominant.setPower(2, 9);
        play(dominant, 0, Row.RANGED);
        choose(dominant, 2);
        assertEquals(9 + 5, dominant.power(2), "all the Frost on the enemy side");

        var fog = given.build();
        fog.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FOG), 3);
        play(fog, 0, Row.RANGED);
        choose(fog, 2);
        assertEquals(4, fog.power(2), "Fog is no Frost");
    }

    @Test
    void archesporeSummonsItsCopiesWhenItDies() {
        // p0: 0 archespore melee, 1 griffin, 2 | deck 3 archespore, 4 (2) | p1: 5
        var state = Given.state().melee(0, card(ARCHESPORE)).hand(0, card(GRIFFIN), unit(2, 1))
                .deck(0, card(ARCHESPORE), unit(4, 2)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(Zone.DECK, state.zoneOf(4));
    }

    @Test
    void cockatriceGrowsForAdjacentBeastsAndPoisonsAWeakerEnemy() {
        // p0: 0 cockatrice, 1 (3) melee, 2 griffin melee, 3 | p1: 4 (5) melee, 5 (7) melee, 6
        var state = Given.state().hand(0, card(COCKATRICE)).melee(0, unit(1, 3), card(GRIFFIN)).hand(0, unit(3, 1))
                .melee(1, unit(4, 5), unit(5, 7)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(4 + 2, state.power(0));
        assertEquals(List.of(4), options(state), "Predator: lower than 6");
        choose(state, 4);
        assertTrue(state.hasStatus(4, Status.POISON));
    }

    @ParameterizedTest
    @CsvSource({"10, 6", "9, 5"})
    void iceTrollGrowsAtTurnEndWithMight(int rangedPower, int trollPower) {
        // p0: 0 troll (5) melee, 1 (10) melee, 2 (10) ranged, 3, 4 | p1: 5
        var state = Given.state().melee(0, card(ICE_TROLL), unit(1, 10)).ranged(0, unit(2, 10))
                .hand(0, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1)).build();
        state.setPower(2, rangedPower);
        play(state, 3, Row.MELEE);
        assertEquals(trollPower, state.power(0));
    }

    @Test
    void werewolfFeedsOnAWeakerEnemy() {
        // p0: 0 werewolf, 1 | p1: 2 (3) melee, 3 (4) melee, 4 (6) melee, 5
        var state = Given.state().hand(0, card(WEREWOLF), unit(1, 1)).melee(1, unit(2, 3), unit(3, 4), unit(4, 6))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(4 + 3, state.power(0));
        assertEquals(3, state.power(2));
    }

    @Test
    void forktailDamagesEveryOtherUnit() {
        // p0: 0 forktail, 1 (3) melee, 2 | p1: 3 (1) melee, 4 (4) ranged, 5
        var state = Given.state().hand(0, card(FORKTAIL)).melee(0, unit(1, 3)).hand(0, unit(2, 1)).melee(1, unit(3, 1))
                .ranged(1, unit(4, 4)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(5, 2, 3), List.of(state.power(0), state.power(1), state.power(4)));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void wyvernStingsFromTheRangedRowAndThrives() {
        // p0: 0 wyvern, 1 wyvern, 2 (8) | p1: 3 (5) melee, 4, 5
        var given = Given.state().hand(0, card(WYVERN), card(WYVERN), unit(2, 8)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1), unit(5, 1));
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 3);
        assertEquals(3, ranged.power(3));
        play(ranged, 4, Row.MELEE);
        play(ranged, 2, Row.MELEE);
        assertEquals(3 + 1, ranged.power(0), "Thrive");

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty());
    }

    @Test
    void cyclopsThrowsAnAdjacentAllyAtAnEnemy() {
        // p0: 0 cyclops, 1 (2) melee, 2 (6) melee, 3 (9) ranged, 4 | p1: 5 (10) melee, 6
        var state = Given.state().hand(0, card(CYCLOPS)).melee(0, unit(1, 2), unit(2, 6)).ranged(0, unit(3, 9))
                .hand(0, unit(4, 1)).melee(1, unit(5, 10)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "adjacent only");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(List.of(5), options(state));
        choose(state, 5);
        assertEquals(10 - 6, state.power(5));
    }

    @Test
    void sirenConsumesOnOrderAndBoostsItsNeighboursWhenItDies() {
        // p0: 0 (3) melee, 1 siren melee, 2 (3) melee, 3 (3) ranged, 4 griffin, 5 | p1: 6
        var state = Given.state().melee(0, unit(0, 3), card(SIREN), unit(2, 3)).ranged(0, unit(3, 3))
                .hand(0, card(GRIFFIN), unit(5, 1)).hand(1, unit(6, 1)).build();
        state.setCharges(1, 1);
        order(state, 1);
        assertEquals(List.of(0, 2, 3), options(state));
        choose(state, 3);
        assertEquals(4 + 3, state.power(1));
        play(state, 4, Row.MELEE);
        choose(state, 1);
        assertEquals(List.of(3 + 2, 3 + 2), List.of(state.power(0), state.power(2)));
    }

    @Test
    void barbegaziConsumesTwice() {
        // p0: 0 barbegazi melee, 1 (2) melee, 2 (3) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(BARBEGAZI), unit(1, 2)).ranged(0, unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 2);
        order(state, 0);
        choose(state, 1);
        assertEquals(6 + 2, state.power(0));
        assertTrue(canUseOrder(state, 0));
        order(state, 0);
        choose(state, 2);
        assertEquals(8 + 3, state.power(0));
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void ancientFogletCountsEnemyRowEffectsAndTheOnesItsSideApplies() {
        // p0: 0 foglet, 1 | p1: 2 (5) melee, 3; leader White Frost
        var state = Given.state().leader(0, card(WHITE_FROST)).hand(0, card(ANCIENT_FOGLET), unit(1, 1))
                .melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FOG), 2);
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 1);
        state.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.FROST), 4);
        play(state, 0, Row.RANGED);
        assertEquals(4 + 3, state.power(0), "the opposite side's row effects");
        assertTrue(state.hasStatus(0, Status.VEIL));
        play(state, 3, Row.MELEE);
        state.setCharges(state.leaderInstance(0), 2);
        leader(state);
        choose(state, 2);
        assertEquals(7 + 2, state.power(0), "the Frost its side applied");
    }
}
