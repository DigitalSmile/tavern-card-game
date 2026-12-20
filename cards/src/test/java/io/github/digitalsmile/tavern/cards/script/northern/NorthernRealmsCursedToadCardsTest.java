package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.CURSE_OF_CORRUPTION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.ARETUZA_STUDENT;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsCursedToadCards] (the Cursed Toad set, ADR 0031). Ids: player 0's cards in the order added,
/// then player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NorthernRealmsCursedToadCardsTest {

    @Test
    void theMaidensShieldCallsBronwenBoostsHerAndLocksHerOnDeath() {
        // p0: 0 shield (14), 1 | p1: 2 curse of corruption, 3; then bronwen
        var state = Given.state().hand(0, card(THE_MAIDENS_SHIELD), unit(1, 1))
                .hand(1, card(CURSE_OF_CORRUPTION), unit(3, 1)).build();
        state.setPower(0, 14);
        play(state, 0, Row.MELEE);
        int bronwen = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(BRONWEN_THE_BOLD, state.def(bronwen).id(), "to the right of self");
        assertEquals(2 + 3, state.power(bronwen), "Grace 14 found her");
        assertTrue(state.hasStatus(0, Status.SHIELD));
        special(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertTrue(state.hasStatus(bronwen, Status.LOCK));
    }

    @Test
    void bronwenInfusesAnAllyThatEchoesBoostsFromOtherAbilities() {
        // p0: 0 bronwen, 1 (3) melee, 2 swallow, 3 | p1: 4
        var state = Given.state().melee(0, card(BRONWEN_THE_BOLD), unit(1, 3)).hand(0, card(SWALLOW), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        assertFalse(canUseOrder(state, 0), "Grace 5");
        state.setPower(0, 5);
        state.setMarks(0, 1); // Grace 5 reached (graceOrder registers it as the first Grace)
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(1 << Infusions.BOLD_ECHO, state.infusions(1));
        special(state, 2);
        choose(state, 1);
        assertEquals(3 + 6 + 6, state.power(1));
    }

    @Test
    void mutageneratorBoostsSameCostAlliesFromMeleeAndSameCostDeckUnitsFromRanged() {
        // p0: 0 mutagenerator, 1 (2) melee, 2, 3 hand, deck 4, 5 (cost 5) | p1: 6, 7
        var state = Given.state().melee(0, card(MUTAGENERATOR), unit(1, 2)).hand(0, unit(2, 1), unit(3, 1))
                .deck(0, unit(4, 1), unit(5, 1, Faction.NORTHERN_REALMS, CardColor.BRONZE, 5))
                .hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(List.of(3, 2), List.of(state.power(1), state.power(2)));
        play(state, 6, Row.MELEE);
        assertEquals(3, state.power(1), "not for the opponent's units");
        play(state, 3, Row.RANGED);
        assertEquals(List.of(2, 1, 1), List.of(state.power(4), state.power(5), state.power(3)));
    }

    @Test
    void travelingPriestessBanksChargesInTheDeckAndSpendsThemOnDeploy() {
        // p0: 0 pilgrimage, 1, 2 priestess melee | p1: 3 (1) melee, 4
        var state = Given.state().hand(0, card(TEMPLE_OF_MELITELE_PILGRIMAGE), unit(1, 1))
                .melee(0, card(TRAVELING_PRIESTESS)).melee(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(Zone.DECK, state.zoneOf(2));
        assertEquals(2, state.bankedCharges(2));

        // p0: 0 priestess (2 banked), 1 | p1: 2
        var deploy = Given.state().hand(0, card(TRAVELING_PRIESTESS), unit(1, 1)).hand(1, unit(2, 1)).build();
        deploy.setBankedCharges(0, 2);
        play(deploy, 0, Row.MELEE);
        assertEquals(List.of(3, 0), List.of(deploy.charges(0), deploy.bankedCharges(0)));
        assertTrue(deploy.hasStatus(0, Status.VEIL));
    }

    @Test
    void travelingPriestessGainsZealWhenInspired() {
        // p0: 0 priestess melee, 1 swallow, 2 | p1: 3
        var state = Given.state().melee(0, card(TRAVELING_PRIESTESS)).hand(0, card(SWALLOW), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertTrue(state.hasStatus(0, Status.ZEAL));
    }

    @Test
    void boholtSpawnsABronzeSoldierAndGrowsWithEverySoldierSpawn() {
        // p0: 0 boholt, 1 reaver hunters melee, 2 | p1: 3; then the copy
        var state = Given.state().melee(0, card(BOHOLT), card(REAVER_HUNTERS)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        int copy = state.instanceCount() - 1;
        assertEquals(List.of(REAVER_HUNTERS, 0, 2), List.of(state.def(copy).id(), state.sideOf(copy), state.indexOf(copy)));
        assertEquals(2 + 2, state.power(0));

        // p0: 0 boholt, 1 | p1: 2
        var formation = Given.state().hand(0, card(BOHOLT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(formation, 0, Row.MELEE);
        assertTrue(formation.hasStatus(0, Status.ZEAL));
    }

    @Test
    void kennetAndGarDestroyAWeakEnemyAndRaiseTheLimitPerSpawnedSoldier() {
        // p0: 0 kennet, 1 boholt, 2 reaver hunters melee, 3 | p1: 4 (2), 5 (3) melee, 6
        var state = Given.state().melee(0, card(KENNET_AND_GAR), card(BOHOLT), card(REAVER_HUNTERS)).hand(0, unit(3, 1))
                .melee(1, unit(4, 2), unit(5, 3)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        var before = state.copy();
        order(before, 0);
        assertEquals(List.of(4), options(before));
        order(state, 1);
        choose(state, 2);
        assertEquals(1, state.counter(0));
        order(state, 0);
        assertEquals(List.of(4, 5), options(state));
        choose(state, 5);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5));
    }

    @Test
    void reaverHuntersCopyThemselvesOneWeakerAndHarassWhenBondedOnMelee() {
        // p0: 0 hunters (4) melee, 1 | p1: 2 (5), 3 (3) melee, 4
        var state = Given.state().melee(0, card(REAVER_HUNTERS)).hand(0, unit(1, 1)).melee(1, unit(2, 5), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, 4);
        order(state, 0);
        int copy = state.instanceCount() - 1;
        assertEquals(List.of(REAVER_HUNTERS, 3, Zone.MELEE), List.of(state.def(copy).id(), state.power(copy), state.zoneOf(copy)));
        play(state, 1, Row.RANGED);
        assertEquals(List.of(3, 3), List.of(state.power(2), state.power(3)), "each copy hit the highest enemy");

        // p0: 0 hunters (1) melee, 1 | p1: 2
        var weak = Given.state().melee(0, card(REAVER_HUNTERS)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        weak.setCharges(0, 1);
        weak.setPower(0, 1);
        int count = weak.instanceCount();
        order(weak, 0);
        assertEquals(count, weak.instanceCount(), "no 0-power copy");
    }

    @Test
    void meliteleBoostsOnDeployAndCyclesWhenShuffledBack() {
        // p0: 0 melitele, 1, 2 (3) melee | p1: 3
        var deploy = Given.state().hand(0, card(MELITELE), unit(1, 1)).melee(0, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(deploy, 0, Row.MELEE);
        choose(deploy, 2);
        assertEquals(3 + 5, deploy.power(2));

        // Maiden with values raised once, then Mother, then Crone
        // p0: 0 pilgrimage, 1, 2 melitele, 3 (3) melee | p1: 4 (1) melee, 5
        var maiden = shuffleMelitele(3);
        assertEquals(3 + 1, maiden.power(3));
        assertEquals(4, maiden.counter(2));
        var mother = shuffleMelitele(1);
        int spawned = mother.instanceCount() - 1;
        var def = mother.def(spawned);
        assertEquals(List.of(Faction.NORTHERN_REALMS, CardType.UNIT, 4, 0, Zone.MELEE),
                List.of(def.faction(), def.type(), def.provision(), mother.sideOf(spawned), mother.zoneOf(spawned)),
                "next to the only allied unit");
        assertEquals(2, mother.counter(2));
        var crone = shuffleMelitele(2);
        assertEquals(1 + 1, crone.power(2));
        assertEquals(3, crone.counter(2), "values up by 1, back to Maiden");
    }

    @Test
    void congregationCreatesThreeNewLegendariesIntoTheDeck() {
        // p0: 0 congregation, 1 | p1: 2
        var state = Given.state().hand(0, card(TEMPLE_OF_MELITELE_CONGREGATION), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        for (int i = 0; i < 3; i++) {
            for (int option : options(state)) {
                var def = DATA.pool().require(option);
                assertEquals(List.of(Faction.NORTHERN_REALMS, CardType.UNIT, Rarity.LEGENDARY),
                        List.of(def.faction(), def.type(), def.rarity()));
            }
            choose(state, options(state).getFirst());
        }
        assertEquals(3, state.zoneSize(0, Zone.DECK));
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void congregationDrawsAUnitBoostedByTheHandSizeAndReturnsACard() {
        // p0: 0 congregation ranged, 1, 2 hand, deck 3 (2), 4 (5) | p1: 5
        var state = Given.state().ranged(0, card(TEMPLE_OF_MELITELE_CONGREGATION)).hand(0, unit(1, 1), unit(2, 1))
                .deck(0, unit(3, 2), unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(3, 4), options(state));
        choose(state, 3);
        assertEquals(2 + 3, state.power(3), "three cards in hand");
        choose(state, 1);
        assertEquals(List.of(Zone.HAND, Zone.DECK), List.of(state.zoneOf(3), state.zoneOf(1)));
    }

    @Test
    void congregationEvolvesAfterItsOwnerWinsARound() {
        for (boolean wins : new boolean[]{true, false}) {
            // p0: 0 congregation, 1, 2 melee | p1: 3 melee, 4 (passed)
            var state = Given.state().hand(0, card(TEMPLE_OF_MELITELE_CONGREGATION), unit(1, 1))
                    .melee(0, unit(2, wins ? 5 : 1)).melee(1, unit(3, 3)).hand(1, unit(4, 1)).passed(1).build();
            apply(state, new Pass());
            assertEquals(2, state.round());
            assertEquals(wins ? TEMPLE_OF_MELITELE_PILGRIMAGE : TEMPLE_OF_MELITELE_CONGREGATION, state.def(0).id(),
                    "wins: " + wins);
        }
    }

    @Test
    void pilgrimageSwapsUnitsIntoBothDecksAndPlaysItsOwnBack() {
        // p0: 0 pilgrimage, 1, 2 (4) melee | p1: 3 (5), 4 (4) melee, 5
        var state = Given.state().hand(0, card(TEMPLE_OF_MELITELE_PILGRIMAGE), unit(1, 1)).melee(0, unit(2, 4))
                .melee(1, unit(3, 5), unit(4, 4)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(List.of(4), options(state), "the same power or less");
        choose(state, 4);
        assertEquals(List.of(Zone.DECK, 0, Zone.DECK, 1), List.of(state.zoneOf(2), state.sideOf(2), state.zoneOf(4),
                state.sideOf(4)));
        assertEquals(2 + 1, state.counter(0));

        apply(state, new Pass());
        order(state, 0);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    /// Melitele on the board with `counter` is shuffled back by Pilgrimage.
    private static GameState shuffleMelitele(int counter) {
        var state = Given.state().hand(0, card(TEMPLE_OF_MELITELE_PILGRIMAGE), unit(1, 1))
                .melee(0, card(MELITELE), unit(3, 3)).melee(1, unit(4, 1)).hand(1, unit(5, 1)).build();
        state.setCounter(2, counter);
        play(state, 0, Row.RANGED);
        choose(state, 2);
        return state;
    }

    @Test
    void damselSummonsAKnightAndItsFirstChapterBoostsAroundGrace() {
        // p0: 0 damsel, deck 1 cintrian knight | p1: 2
        var state = Given.state().hand(0, card(DAMSEL_IN_DISTRESS)).deck(0, card(CINTRIAN_KNIGHT)).hand(1, unit(2, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(1), "Prologue: Summon a bronze Knight");

        // p0: 0 damsel (chapter 1), 1 knight (5), 2 (melee), 3 aretuza student (ranged) | p1: 4
        var graced = Given.state().melee(0, card(DAMSEL_IN_DISTRESS), card(CINTRIAN_KNIGHT), unit(2, 1))
                .ranged(0, card(ARETUZA_STUDENT)).hand(1, unit(4, 1)).build();
        graced.setCounter(0, 1);
        graced.setPower(1, 5);
        graced.setCharges(3, 1);
        graced.setCounter(3, 1);
        order(graced, 3);
        choose(graced, 1);
        assertEquals(8, graced.power(1), "boost 1, Grace 6: boost self by 2");
        assertEquals(3, graced.power(2), "Chapter 1: the Grace unit's neighbour gets 2");
    }

    @Test
    void knightErrantFollowsItsNeighboursAndShieldsThemAtGraceNine() {
        // p0: 0 (boosted 4), 1 knight-errant, 2 (damaged 1), 3 | p1: 4
        var state = Given.state().melee(0, unit(1, 3), card(KNIGHT_ERRANT), unit(3, 3)).hand(0, unit(4, 1))
                .hand(1, unit(5, 1)).build();
        state.setPower(0, 4);
        state.setPower(2, 1);
        play(state, 3, Row.RANGED);
        assertEquals(List.of(3, 0), List.of(state.power(1), state.armor(1)),
                "+1 for the boosted neighbour, 1 damage for the damaged one (taken by its armor)");

        // p0: 0, 1 knight-errant (8), 2 | ...
        var graced = Given.state().melee(0, unit(1, 3), card(KNIGHT_ERRANT), unit(3, 3)).hand(0, unit(4, 1))
                .hand(1, unit(5, 1)).build();
        graced.setPower(1, 8);
        graced.setPower(0, 4);
        play(graced, 3, Row.RANGED);
        assertEquals(9, graced.power(1));
        assertTrue(graced.hasStatus(0, Status.SHIELD) && graced.hasStatus(2, Status.SHIELD), "Grace 9");
        assertTrue((graced.infusions(0) & 1 << Infusions.SHIELD_GUARD) != 0);
    }

    @Test
    void squireBoostsTheNextUnitAndDrillsAKnight() {
        // p0: 0 squire (melee), 1 cintrian knight, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(SQUIRE)).hand(0, card(CINTRIAN_KNIGHT), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        play(state, 1, Row.MELEE);
        assertEquals(8, state.power(1), "3 + 2, the drill at the end of the turn, then its Grace 6: +2");
        assertEquals(0, state.counter(0), "the boost was used up");
        play(state, 3, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(1, state.power(2), "only the next unit");
        assertEquals(9, state.power(1), "drilled again at the end of the turn");
    }
}
