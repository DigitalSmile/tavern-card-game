package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.gwent.cards.script.Harness.DATA;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.leader;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersBaseSetCards.*;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersLeaderCards.WHITE_FROST;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.ABAYA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.BRIDGE_TROLL;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.GRIFFIN;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.IMPERIAL_MANTICORE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.ROTFIEND;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.FRIGHTENER_AWAKENED;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.HARPY;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters base set beyond the starter deck (the expansion's slice 2). Ids: player 0's cards in
/// the order added, then player 1's; a created card is the newest instance. Playing a card ends the
/// turn, so a turn-end ability is reached by playing a filler. Griffin and Forktail stand in where a
/// death is needed.
@Tag("data")
class MonstersBaseSetCardsTest {

    private static int melee(int side) {
        return new RowRef(side, Row.MELEE).code();
    }

    private static int ranged(int side) {
        return new RowRef(side, Row.RANGED).code();
    }

    // ---------------------------------------------------------------- artifact and specials

    @Test
    void frightenerDormantAwakensAfterThreeAlliedDeaths() {
        // p0: 0 dormant melee, 1 (1), 2 (1), 3 (1) melee, 4 | p1: 5 forktail, 6 forktail, 7
        var given = Given.state().melee(0, card(FRIGHTENER_DORMANT), unit(1, 1), unit(2, 1), unit(3, 1))
                .hand(0, unit(4, 1)).hand(1, card(FORKTAIL), card(FORKTAIL), unit(7, 1)).turnOf(1);
        var three = given.build();
        play(three, 5, Row.MELEE);
        assertEquals(FRIGHTENER_AWAKENED, three.def(0).id());
        assertEquals(Zone.MELEE, three.zoneOf(0));
        assertEquals(12, three.power(0));
        assertTrue(three.hasStatus(0, Status.IMMUNITY));

        var two = given.build();
        two.setPower(3, 2);
        play(two, 5, Row.MELEE);
        assertEquals(FRIGHTENER_DORMANT, two.def(0).id());
        assertEquals(2, two.counter(0));
    }

    @Test
    void arachasNestSpawnsFourDronesOnAChosenRow() {
        // p0: 0 nest, 1 | p1: 2
        var state = Given.state().hand(0, card(ARACHAS_NEST), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        assertEquals(List.of(melee(0), ranged(0)), options(state));
        choose(state, ranged(0));
        assertEquals(4, state.zoneSize(0, Zone.RANGED));
        for (int i = 1; i <= 4; i++) {
            int drone = state.instanceCount() - i;
            assertEquals(DRONE, state.def(drone).id());
            assertEquals(Zone.RANGED, state.zoneOf(drone));
        }
    }

    @Test
    void devanaRunestoneCreatesAndPlaysABronzeMonstersCard() {
        // p0: 0 runestone, 1 | p1: 2
        var state = Given.state().hand(0, card(DEVANA_RUNESTONE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        var offers = options(state);
        assertEquals(3, Set.copyOf(offers).size());
        for (int offer : offers) {
            var def = DATA.pool().require(offer);
            assertEquals(List.of(Faction.MONSTERS, CardColor.BRONZE), List.of(def.faction(), def.color()));
        }
        int pick = offers.stream().filter(id -> DATA.pool().require(id).type() == CardType.UNIT).findFirst()
                .orElse(offers.getFirst());
        choose(state, pick);
        if (DATA.pool().require(pick).type() == CardType.UNIT) {
            choose(state, melee(0));
        }
        int created = state.instanceCount() - 1;
        assertTrue(state.def(created).id() == pick || state.def(created).id() != DEVANA_RUNESTONE);
    }

    @Test
    void parasiteDamagesAnEnemyOrBoostsAnAlly() {
        // p0: 0 parasite, 1 parasite, 2 (4) melee, 3 | p1: 4 (8) melee, 5
        var state = Given.state().hand(0, card(PARASITE), card(PARASITE)).melee(0, unit(2, 4)).hand(0, unit(3, 1))
                .melee(1, unit(4, 8)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 4), options(state));
        choose(state, 4);
        assertEquals(2, state.power(4));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 2);
        assertEquals(10, state.power(2));
    }

    @Test
    void imlerithsWrathHitsWithTheTallestAllyOrDestroysOnFrost() {
        // p0: 0 wrath, 1 wrath, 2 (7) melee, 3 (3) ranged, 4 | p1: 5 (9) melee, 6 (9) ranged, 7
        var state = Given.state().hand(0, card(IMLERITHS_WRATH), card(IMLERITHS_WRATH)).melee(0, unit(2, 7))
                .ranged(0, unit(3, 3)).hand(0, unit(4, 1)).melee(1, unit(5, 9)).ranged(1, unit(6, 9)).hand(1, unit(7, 1))
                .build();
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        special(state, 0);
        choose(state, 5);
        assertEquals(9 - 7, state.power(5));
        play(state, 7, Row.MELEE);
        special(state, 1);
        choose(state, 6);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(6), "on a row with Frost");
    }

    @Test
    void theNaglfarPlaysOneOfTwoGoldsAndPutsTheOtherOnTop() {
        // p0: 0 naglfar, 1 | deck 2 (4), 3 gold (5), 4 gold (6), 5 (4) top | p1: 6
        var state = Given.state().hand(0, card(THE_NAGLFAR), unit(1, 1))
                .deck(0, unit(2, 4), unit(3, 5, Faction.MONSTERS, CardColor.GOLD, 8),
                        unit(4, 6, Faction.MONSTERS, CardColor.GOLD, 8), unit(5, 4))
                .hand(1, unit(6, 1)).build();
        special(state, 0);
        assertEquals(Set.of(3, 4), Set.copyOf(options(state)));
        choose(state, 4);
        choose(state, ranged(0));
        assertEquals(Zone.RANGED, state.zoneOf(4));
        assertEquals(3, state.cardAt(0, Zone.DECK, state.zoneSize(0, Zone.DECK) - 1), "the other on top");
        assertTrue(state.remembered(0).isEmpty());
    }

    @Test
    void theNaglfarPlaysALoneGoldOutright() {
        // p0: 0 naglfar, 1 | deck 2 (4), 3 gold (5) | p1: 4
        var state = Given.state().hand(0, card(THE_NAGLFAR), unit(1, 1))
                .deck(0, unit(2, 4), unit(3, 5, Faction.MONSTERS, CardColor.GOLD, 8)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(melee(0), ranged(0)), options(state), "the gold's row");
        choose(state, melee(0));
        assertEquals(Zone.MELEE, state.zoneOf(3));
    }

    @Test
    void whisperingHillockPlaysAUnitWithARealDeathwish() {
        // p0: 0 hillock, 1 | deck 2 troll, 3 abaya, 4 (4) | p1: 5
        var state = Given.state().hand(0, card(WHISPERING_HILLOCK), unit(1, 1))
                .deck(0, card(BRIDGE_TROLL), card(ABAYA), unit(4, 4)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state), "Abaya only names Deathwish");
        choose(state, 2);
        choose(state, melee(0));
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    // ---------------------------------------------------------------- bronzes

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

    @Test
    void wildHuntHoundGrowsAtTurnEndWhileDominant() {
        // p0: 0 hound melee, 1, 2 | p1: 3 (3) melee, 4
        var given = Given.state().melee(0, card(WILD_HUNT_HOUND)).hand(0, unit(1, 1), unit(2, 1)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1));
        var dominant = given.build();
        play(dominant, 1, Row.MELEE);
        assertEquals(5, dominant.power(0));
        var weak = given.build();
        weak.setPower(3, 9);
        play(weak, 1, Row.MELEE);
        assertEquals(4, weak.power(0));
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

    @Test
    void iceTrollGrowsAtTurnEndWithMight() {
        // p0: 0 troll melee, 1 (10) melee, 2 (10) ranged, 3, 4 | p1: 5
        var given = Given.state().melee(0, card(ICE_TROLL), unit(1, 10)).ranged(0, unit(2, 10))
                .hand(0, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1));
        var mighty = given.build();
        play(mighty, 3, Row.MELEE);
        assertEquals(5 + 1, mighty.power(0));
        var weak = given.build();
        weak.setPower(2, 9);
        play(weak, 3, Row.MELEE);
        assertEquals(5, weak.power(0));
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

    // ---------------------------------------------------------------- the Crones

    @Test
    void brewessGainsAChargeForEachCronePlayed() {
        // p0: 0 brewess, 1 whispess, 2 weavess, 3 (2) melee, 4 (2) melee, 5 | p1: 6 (5) melee, 7, 8, 9
        var state = Given.state().hand(0, card(BREWESS), card(WHISPESS), card(WEAVESS)).melee(0, unit(3, 2), unit(4, 2))
                .hand(0, unit(5, 1)).melee(1, unit(6, 5)).hand(1, unit(7, 1), unit(8, 1), unit(9, 1)).build();
        play(state, 1, Row.RANGED);
        choose(state, 6);
        assertEquals(1, state.counter(0), "counted from the hand");
        play(state, 7, Row.MELEE);
        play(state, 0, Row.RANGED);
        assertEquals(2, state.charges(0), "the printed charge and the Crone before");
        assertTrue(canUseOrder(state, 0), "Zeal: the turn stays open");
        order(state, 0);
        choose(state, 3);
        assertEquals(6 + 2, state.power(0));
        assertEquals(1, state.charges(0));
        apply(state, new EndTurn());
        play(state, 8, Row.MELEE);
        play(state, 2, Row.RANGED);
        choose(state, 4);
        assertEquals(2, state.charges(0), "a Crone played while on the board");
    }

    @Test
    void whispessAndWeavessScaleWithTheCronesPlayedBefore() {
        // p0: 0 whispess, 1 weavess, deck 2 brewess, 3 (3) melee, 4 | p1: 5 (9) melee, 6, 7, 8
        var state = Given.state().hand(0, card(WHISPESS), card(WEAVESS)).deck(0, card(BREWESS)).melee(0, unit(3, 3))
                .hand(0, unit(4, 1)).melee(1, unit(5, 9)).hand(1, unit(6, 1), unit(7, 1), unit(8, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 5);
        assertEquals(9 - 2, state.power(5));
        play(state, 6, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(List.of(3, 0), options(state));
        choose(state, 3);
        assertEquals(3 + 2 + 2, state.power(3), "one Crone before");
        assertEquals(2, state.counter(2), "counted in the deck");
    }

    @Test
    void oldSpeartipAsleepWakesSpeartipGrownWhenItsTimerRuns() {
        // p0: 0 asleep melee, 1 | deck 2 speartip, 3 (2) | p1: 4
        var state = Given.state().melee(0, card(OLD_SPEARTIP_ASLEEP)).hand(0, unit(1, 1))
                .deck(0, card(OLD_SPEARTIP), unit(3, 2)).hand(1, unit(4, 1)).build();
        state.setTimer(0, 1);
        play(state, 1, Row.RANGED);
        assertEquals(Zone.BANISHED, state.zoneOf(0));
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertEquals(List.of(12 + 6, 12 + 6), List.of(state.basePower(2), state.power(2)));
    }

    @Test
    void oldSpeartipAsleepWakesSpeartipAsIsWhenDamaged() {
        // p0: 0 asleep melee, 1 | deck 2 speartip | p1: 3 warrior, 4 warrior, 5 (no Dominance: no Frost)
        var given = Given.state().melee(0, card(OLD_SPEARTIP_ASLEEP)).hand(0, unit(1, 1)).deck(0, card(OLD_SPEARTIP))
                .hand(1, card(WILD_HUNT_WARRIOR), card(WILD_HUNT_WARRIOR), unit(5, 1)).turnOf(1);
        var armor = given.build();
        play(armor, 3, Row.MELEE);
        choose(armor, 0);
        assertEquals(Zone.BANISHED, armor.zoneOf(0), "its last armor went");
        assertEquals(Zone.MELEE, armor.zoneOf(2));
        assertEquals(12, armor.power(2));

        var power = given.build();
        power.setArmor(0, 0);
        play(power, 3, Row.MELEE);
        choose(power, 0);
        assertEquals(Zone.BANISHED, power.zoneOf(0), "its power went");
        assertEquals(Zone.MELEE, power.zoneOf(2));

        var scratch = given.build();
        scratch.setArmor(0, 3);
        play(scratch, 3, Row.MELEE);
        choose(scratch, 0);
        assertEquals(Zone.MELEE, scratch.zoneOf(0), "armor left: no damage taken");
        assertEquals(Zone.DECK, scratch.zoneOf(2));
    }

    // ---------------------------------------------------------------- golds

    @Test
    void golyatLetsTheOpponentSummonTheirTallestDeckUnitOpposite() {
        // p0: 0 golyat ranged, 1 griffin, 2 | p1: 3, deck 4 (3), 5 (8), 6 (5)
        var state = Given.state().ranged(0, card(GOLYAT)).hand(0, card(GRIFFIN), unit(2, 1)).hand(1, unit(3, 1))
                .deck(1, unit(4, 3), unit(5, 8), unit(6, 5)).build();
        play(state, 1, Row.RANGED);
        choose(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(5));
        assertEquals(1, state.sideOf(5));
    }

    @Test
    void whispessTributePlaysAnOrganicCardFromTheDeckOnTheRangedRow() {
        // p0: 0 tribute, 1 tribute, 2 | deck 3 nest, 4 (4) | p1: 5, 6
        var given = Given.state().hand(0, card(WHISPESS_TRIBUTE), card(WHISPESS_TRIBUTE), unit(2, 1))
                .deck(0, card(ARACHAS_NEST), unit(4, 4)).hand(1, unit(5, 1), unit(6, 1));
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(3), options(ranged));
        choose(ranged, 3);
        choose(ranged, melee(0));
        assertEquals(4, ranged.zoneSize(0, Zone.MELEE));

        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty());
    }

    @Test
    void geelsPlaysAWildHuntSpecialOrAnyWildHuntCardWithDevotion() {
        // p0: 0 ge'els, 1 | deck 2 wrath, 3 hound, 4 (4) | p1: 5 (6) melee, 6
        var devotion = Given.state().home(0, Faction.MONSTERS).hand(0, card(GEELS), unit(1, 1)).deck(0, card(IMLERITHS_WRATH), card(WILD_HUNT_HOUND), unit(4, 4))
                .melee(1, unit(5, 6)).hand(1, unit(6, 1)).build();
        play(devotion, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(devotion));
        choose(devotion, 3);
        choose(devotion, melee(0));
        assertEquals(Zone.MELEE, devotion.zoneOf(3));

        // p0: 0 ge'els, 1 Neutral | deck 2 wrath, 3 hound | p1: 4 (6) melee, 5
        var mixed = Given.state().home(0, Faction.MONSTERS).hand(0, card(GEELS), unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .deck(0, card(IMLERITHS_WRATH), card(WILD_HUNT_HOUND)).melee(1, unit(4, 6)).hand(1, unit(5, 1)).build();
        play(mixed, 0, Row.MELEE);
        assertEquals(List.of(2), options(mixed), "no Devotion: specials only");
        choose(mixed, 2);
        choose(mixed, 4);
        assertEquals(6 - 2, mixed.power(4), "Imlerith's Wrath hits with Ge'els");
    }

    @Test
    void arachasBehemothSpawnsTwoDronesAndBoostsTheRowsInsectoids() {
        // p0: 0 behemoth, 1 drone melee, 2 drone ranged, 3 (2) melee, 4 | p1: 5
        var state = Given.state().hand(0, card(ARACHAS_BEHEMOTH)).melee(0, card(DRONE)).ranged(0, card(DRONE))
                .melee(0, unit(3, 2)).hand(0, unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(5, state.zoneSize(0, Zone.MELEE));
        int first = state.instanceCount() - 2;
        int second = state.instanceCount() - 1;
        assertEquals(List.of(DRONE, DRONE), List.of(state.def(first).id(), state.def(second).id()));
        assertEquals(List.of(2, 2, 3 + 1, 1, 2), List.of(state.power(first), state.power(second), state.power(0),
                state.power(2), state.power(3)), "the new Drones and this row's Insectoids, the ranged Drone not");
    }

    @Test
    void nithralStrikesHarderWithDominanceFromTheMeleeRow() {
        // p0: 0 nithral melee, 1 nithral ranged, 2 (9) melee, 3 | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(NITHRAL)).ranged(0, card(NITHRAL)).melee(0, unit(2, 9)).hand(0, unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setCharges(0, -1);
        state.setCharges(1, -1);
        assertFalse(canUseOrder(state, 1), "Order (Melee)");
        order(state, 0);
        choose(state, 4);
        assertEquals(5 - 2, state.power(4));
        assertFalse(canUseOrder(state, 0), "Cooldown");
        state.setPower(2, 1);
        state.setPower(4, 9);
        state.setCooldown(0, 0);
        order(state, 0);
        choose(state, 4);
        assertEquals(9 - 1, state.power(4), "no Dominance");
    }

    @Test
    void alphaWerewolfBoostsAHandBeastOnMeleeAndTheBoardsBeastsOnRanged() {
        // p0: 0 alpha, 1 alpha, 2 griffin hand, 3 (1) hand, 4 griffin melee, 5 (2) melee | p1: 6, 7
        var given = Given.state().hand(0, card(ALPHA_WEREWOLF), card(ALPHA_WEREWOLF), card(GRIFFIN), unit(3, 1))
                .melee(0, card(GRIFFIN), unit(5, 2)).hand(1, unit(6, 1), unit(7, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(1, 2), options(melee), "Beasts in hand");
        choose(melee, 2);
        assertEquals(9 + 3, melee.power(2), "three cards in hand");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(4 + 1, 9 + 1, 2), List.of(ranged.power(0), ranged.power(4), ranged.power(5)));
    }

    @Test
    void imlerithDrawsThenDiscardsAndGrowsByADiscardedUnit() {
        // p0: 0 imlerith, 1 imlerith, 2 special | deck 3 (6) top | p1: 4, 5
        var given = Given.state().hand(0, card(IMLERITH), card(IMLERITH), special(2)).deck(0, unit(3, 6))
                .hand(1, unit(4, 1), unit(5, 1));
        var unit = given.build();
        play(unit, 0, Row.MELEE);
        assertEquals(Zone.HAND, unit.zoneOf(3), "drawn");
        assertEquals(List.of(1, 2, 3), options(unit));
        choose(unit, 3);
        assertEquals(Zone.GRAVEYARD, unit.zoneOf(3));
        assertEquals(3 + 6, unit.power(0));

        var special = given.build();
        play(special, 0, Row.MELEE);
        choose(special, 2);
        assertEquals(3, special.power(0));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(Zone.DECK, ranged.zoneOf(3));
    }

    @Test
    void caranthirSpawnsAOnePowerCopyOfACheapHandUnit() {
        // p0: 0 caranthir, 1 griffin (5 prov), 2 Neutral, 3 gold 11 prov, 4 special | p1: 5
        var state = Given.state().hand(0, card(CARANTHIR_AR_FEINIEL), card(GRIFFIN),
                        unit(2, 1, Faction.NEUTRAL, CardColor.BRONZE, 4), unit(3, 1, Faction.MONSTERS, CardColor.GOLD, 11),
                        special(4))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        int copy = state.instanceCount() - 1;
        assertEquals(GRIFFIN, state.def(copy).id());
        assertEquals(Zone.RANGED, state.zoneOf(copy));
        assertEquals(1, state.power(copy));
        assertEquals(Zone.HAND, state.zoneOf(1));
    }

    @Test
    void addaStrigaEatsTokensAndDoublesHerOwn() {
        // p0: 0 adda, 1 drone melee, 2 (3) melee, 3 | p1: 4 harpy token melee, 5 (8) melee, 6
        var state = Given.state().hand(0, card(ADDA_STRIGA)).melee(0, card(DRONE), unit(2, 3)).hand(0, unit(3, 1))
                .melee(1, card(HARPY), unit(5, 8)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(1, 4), options(state), "Tokens with lower power");
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(7 + 2, state.power(0), "doubled");

        var enemy = Given.state().hand(0, card(ADDA_STRIGA)).melee(0, card(DRONE)).hand(0, unit(2, 1))
                .melee(1, card(HARPY)).hand(1, unit(4, 1)).build();
        play(enemy, 0, Row.MELEE);
        order(enemy, 0);
        choose(enemy, 3);
        assertEquals(7 + 6, enemy.power(0));
    }

    @Test
    void jotunnGrowsByTheIceGiantsOfItsStartingDeck() {
        // p0: 0 jotunn, 1 | deck 2 giant, 3 giant (graveyard) | p1: 4
        var state = Given.state().hand(0, card(JOTUNN), unit(1, 1)).deck(0, card(ICE_GIANT)).graveyard(0, card(ICE_GIANT))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(1 + 7 + 7, state.power(0));
        var none = Given.state().hand(0, card(JOTUNN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(none, 0, Row.MELEE);
        assertEquals(1, none.power(0));
    }

    @Test
    void weavessIncantationConsumesAndTriggersDeathwishesPlayedOnTheRangedRow() {
        // p0: 0 incantation, 1 troll, 2 troll, 3 (2) melee, 4 | p1: 5, 6, 7
        var state = Given.state().hand(0, card(WEAVESS_INCANTATION), card(BRIDGE_TROLL), card(BRIDGE_TROLL))
                .melee(0, unit(3, 2)).hand(0, unit(4, 1)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(canUseOrder(state, 0), "Zeal: the turn stays open");
        apply(state, new EndTurn());
        play(state, 5, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(2 + 4, state.power(3), "the troll's Deathwish, the troll alive");
        assertEquals(Zone.MELEE, state.zoneOf(1));
        order(state, 0);
        assertEquals(List.of(3, 1), options(state));
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(5 + 4 + 4, state.power(0), "the eaten troll's Deathwish finds her lowest, then the meal");
        assertEquals(6, state.power(3));

        var melee = Given.state().hand(0, card(WEAVESS_INCANTATION), card(BRIDGE_TROLL)).melee(0, unit(2, 2))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(melee, 0, Row.MELEE);
        apply(melee, new EndTurn());
        play(melee, 4, Row.MELEE);
        play(melee, 1, Row.MELEE);
        assertEquals(2, melee.power(2), "not from the melee row");
    }

    @Test
    void sheTrollGrowsForDeathsDuringHerTurnOnTheMeleeRow() {
        // p0: 0 she-troll melee, 1 she-troll ranged, 2 griffin, 3 (1) melee, 4 | p1: 5 forktail, 6
        var state = Given.state().melee(0, card(SHE_TROLL_OF_VERGEN)).ranged(0, card(SHE_TROLL_OF_VERGEN))
                .hand(0, card(GRIFFIN)).melee(0, unit(3, 1)).hand(0, unit(4, 1)).hand(1, card(FORKTAIL), unit(6, 1)).build();
        play(state, 2, Row.MELEE);
        choose(state, 3);
        assertEquals(List.of(5 + 2, 5), List.of(state.power(0), state.power(1)));
        play(state, 5, Row.MELEE);
        assertEquals(List.of(7 - 1, 5 - 1), List.of(state.power(0), state.power(1)), "Forktail's damage, no growth");
    }

    @Test
    void ruehinReturnsFromTheGraveyardAndEatsTheWeakestAlly() {
        // p0: 0 ruehin ranged, 1 griffin, 2 (3) melee, 3 (2) ranged, 4 | p1: 5
        var state = Given.state().ranged(0, card(RUEHIN)).hand(0, card(GRIFFIN)).melee(0, unit(2, 3)).ranged(0, unit(3, 2))
                .hand(0, unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(List.of(0, 3), options(state));
        choose(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3), "the lowest ally, eaten");
        assertEquals(4 + 2, state.power(0));
    }

    @Test
    void twoRuehinsDoNotEatEachOtherWithoutEnd() {
        // p0: 0 ruehin melee, 1 ruehin melee, 2 griffin, 3 | p1: 4
        var state = Given.state().melee(0, card(RUEHIN), card(RUEHIN)).hand(0, card(GRIFFIN), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 2, Row.MELEE);
        choose(state, 0);
        // The first Ruehin returns and eats the Griffin, the only ally that is not a Ruehin (rules.md item 319).
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(Zone.MELEE, state.zoneOf(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(DATA.pool().require(RUEHIN).power() + DATA.pool().require(GRIFFIN).power(), state.power(0));
    }

    @Test
    void arachasQueenEatsAnAllyAndSpawnsItBackWhenSheDies() {
        // p0: 0 queen, 1 (4) melee, 2 griffin, 3 | p1: 4, 5
        var state = Given.state().hand(0, card(ARACHAS_QUEEN)).melee(0, unit(1, 4)).hand(0, card(GRIFFIN), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(5 + 4, state.power(0));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        play(state, 4, Row.MELEE);
        order(state, 0);
        choose(state, ranged(0));
        assertEquals(4, state.zoneSize(0, Zone.RANGED), "the Nest's Drones");
        play(state, 2, Row.MELEE);
        choose(state, 0);
        int copy = state.instanceCount() - 1;
        assertEquals(state.def(1).id(), state.def(copy).id());
        assertEquals(Zone.MELEE, state.zoneOf(copy));
        assertEquals(4, state.power(copy));
    }

    @Test
    void brewessRitualSummonsTwoBronzeDeathwishUnitsWhenSheDies() {
        // p0: 0 ritual melee, 1 griffin, 2 | deck 3 troll, 4 abaya, 5 rotfiend, 6 (2) | p1: 7
        var state = Given.state().melee(0, card(BREWESS_RITUAL)).hand(0, card(GRIFFIN), unit(2, 1))
                .deck(0, card(BRIDGE_TROLL), card(ABAYA), card(ROTFIEND), unit(6, 2)).hand(1, unit(7, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(List.of(Zone.MELEE, Zone.DECK, Zone.MELEE, Zone.DECK),
                List.of(state.zoneOf(3), state.zoneOf(4), state.zoneOf(5), state.zoneOf(6)));
    }

    @Test
    void unseenElderBleedsAnEnemyThenAnotherEachTurnAndTicksThemWithDevotion() {
        // p0: 0 elder, 1, 2 | p1: 3 (6) melee, 4 (6) ranged, 5 (1) hand
        var state = Given.state().home(0, Faction.MONSTERS).hand(0, card(UNSEEN_ELDER), unit(1, 1), unit(2, 1)).melee(1, unit(3, 6)).ranged(1, unit(4, 6))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(List.of(-3, -2), List.of(state.vitality(3), state.vitality(4)),
                "Bleeding (4) ticked by Devotion at the turn's end, then (2) for the other");
        assertEquals(List.of(6 - 1, 6), List.of(state.power(3), state.power(4)), "the fresh Bleeding waits");
        play(state, 5, Row.MELEE);
        assertEquals(List.of(-2, -1), List.of(state.vitality(3), state.vitality(4)), "their own turn's ticks");
        assertEquals(List.of(4, 5), List.of(state.power(3), state.power(4)));
    }

    @Test
    void unseenElderWithoutDevotionLeavesTheTicksToTheOpponentsTurn() {
        // p0: 0 elder, 1 Neutral | p1: 2 (6) melee, 3
        var state = Given.state().hand(0, card(UNSEEN_ELDER), unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .melee(1, unit(2, 6)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(6, state.power(2));
        assertEquals(-4, state.vitality(2));
    }

    @Test
    void regisRebornDrainsThroughArmorAndGrowsInHandWhileAnEnemyBleeds() {
        // p0: 0 regis, 1 regis, 2, 3 | p1: 4 (5) 2 armor melee, 5 (2) melee, 6, 7
        var state = Given.state().hand(0, card(REGIS_REBORN), card(REGIS_REBORN), unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 5), unit(5, 2)).hand(1, unit(6, 1), unit(7, 1)).build();
        state.setArmor(4, 2);
        play(state, 0, Row.MELEE);
        choose(state, 4);
        assertEquals(List.of(2, 2), List.of(state.power(4), state.armor(4)), "armor ignored");
        assertEquals(1 + 3, state.power(0));
        assertEquals(1, state.basePower(1), "no Bleeding yet");
        state.setVitality(5, -2);
        play(state, 6, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(List.of(2, 2), List.of(state.basePower(1), state.power(1)), "an enemy bleeds at its turn's end");
        play(state, 7, Row.MELEE);
        assertEquals(2, state.basePower(1), "not at the opponent's");

        var small = Given.state().hand(0, card(REGIS_REBORN), unit(1, 1)).melee(1, unit(2, 2)).hand(1, unit(3, 1)).build();
        play(small, 0, Row.MELEE);
        choose(small, 2);
        assertEquals(Zone.GRAVEYARD, small.zoneOf(2));
        assertEquals(1 + 2, small.power(0), "only the damage dealt");
    }

    @Test
    void morvuddGrowsEveryOwnTurnEndInHandDeckOrGraveyard() {
        // p0: 0 morvudd hand, 1 morvudd deck, 2 morvudd graveyard, 3, 4 | p1: 5, 6
        var state = Given.state().hand(0, card(MORVUDD)).deck(0, card(MORVUDD)).graveyard(0, card(MORVUDD))
                .hand(0, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 3, Row.MELEE);
        for (int id = 0; id < 3; id++) {
            assertEquals(List.of(2, 2), List.of(state.basePower(id), state.power(id)), "card " + id);
        }
        play(state, 5, Row.MELEE);
        assertEquals(2, state.basePower(0), "the opponent's turn");
        play(state, 0, Row.MELEE);
        assertEquals(2, state.power(0), "on the board it stops");
    }
}
