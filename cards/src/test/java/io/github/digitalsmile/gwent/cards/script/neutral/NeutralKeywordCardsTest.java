package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards with Poison, Deathblow, Seize, Adrenaline, Bonded and Barricade (M2 batch 4).
@Tag("data")
class NeutralKeywordCardsTest {

    @Test
    void kingCobraPoisonsAndTheSecondPoisonKills() {
        // p0: 0 cobra, 1 cobra | p1: 2 (9) board, 3
        var state = Given.state().hand(0, card(KING_COBRA), card(KING_COBRA)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.POISON));
        play(state, 3, Row.MELEE);
        play(state, 1, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void maraalPoisonsOnDeployAndWithItsMeleeOrder() {
        // p0: 0 maraal, 1 | p1: 2 (9) board, 3
        var state = Given.state().hand(0, card(MARAAL), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void basiliskVenomPoisonsAnyUnit() {
        // p0: 0 venom (melee), 1 | p1: 2 (5) poisoned, 3
        var state = Given.state().melee(0, card(BASILISK_VENOM)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.POISON);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void devilsPuffballPoisonsTheVictimsNeighbours() {
        // p0: 0 puffball, 1 | p1: 2 (5), 3 (3), 4 (5) melee, 5
        var state = Given.state().hand(0, card(DEVILS_PUFFBALL), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 3), unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertTrue(state.hasStatus(2, Status.POISON));
        assertTrue(state.hasStatus(4, Status.POISON));
    }

    @Test
    void arachasVenomAlsoHitsTheNeighboursOfItsVictim() {
        var state = Given.state().hand(0, card(ARACHAS_VENOM), unit(1, 1))
                .melee(1, unit(2, 4), unit(3, 3), unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(1, 3), List.of(state.power(2), state.power(4)));
    }

    @Test
    void arachasVenomDoesNothingMoreWithoutAKill() {
        var state = Given.state().hand(0, card(ARACHAS_VENOM), unit(1, 1))
                .melee(1, unit(2, 4), unit(3, 9), unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(4, 6, 6), List.of(state.power(2), state.power(3), state.power(4)));
    }

    @Test
    void dancingStarHitsTheUnitToTheRightForOneLess() {
        var state = Given.state().hand(0, card(DANCING_STAR), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 3), unit(4, 6)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(5, 4), List.of(state.power(2), state.power(4)));
    }

    @Test
    void northernWindBanishesItsVictim() {
        var state = Given.state().hand(0, card(NORTHERN_WIND), unit(1, 1)).melee(1, unit(2, 4))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
    }

    @Test
    void samumMovesTheNeighboursToTheOtherRow() {
        var state = Given.state().hand(0, card(SAMUM), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 3), unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(state.zoneOf(2), state.zoneOf(4)));
    }

    @Test
    void gregoireGrowsAndShieldsWhenHisMeleeDeployKills() {
        // p0: 0 gregoire, 1 | p1: 2 (1), 3
        var state = Given.state().hand(0, card(GREGOIRE_DE_GORGON), unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(12, state.power(0));
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void vigosMuzzleLocksAndSeizesAUnitWithSixOrLessPower() {
        // p0: 0 muzzle, 1 | p1: 2 (6), 3 (7), 4
        var state = Given.state().hand(0, card(VIGOS_MUZZLE), unit(1, 1)).melee(1, unit(2, 6), unit(3, 7))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(0, state.sideOf(2));
        assertTrue(state.hasStatus(2, Status.LOCK));
        assertTrue(state.hasStatus(2, Status.SPYING));
    }

    @Test
    void eskelSummonsVesemirAndLambertWithAdrenaline() {
        // p0: 0 eskel, 1, 2 hand; deck 3 vesemir, 4 lambert | p1: 5
        var state = Given.state().hand(0, card(ESKEL), unit(1, 1), unit(2, 1)).deck(0, card(VESEMIR), card(LAMBERT))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void lambertSummonsNobodyWithAFullerHand() {
        // p0: 0 lambert, 1-5 hand; deck 6 eskel | p1: 7
        var state = Given.state().hand(0, card(LAMBERT), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1))
                .deck(0, card(ESKEL)).hand(1, unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.DECK, state.zoneOf(6));
    }

    @Test
    void vesemirSummonsTheOthers() {
        var state = Given.state().hand(0, card(VESEMIR)).deck(0, card(ESKEL), card(LAMBERT)).hand(1, unit(5, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(3, state.zoneSize(0, Zone.MELEE));
    }

    @Test
    void cutthroatDestroysAWeakerUnitWhenBonded() {
        // p0: 0 cutthroat (hand), 1 | p1: 2 (4), 3 (2), 4 (5), 5
        var lone = Given.state().hand(0, card(CUTTHROAT), unit(1, 1)).melee(1, unit(2, 4), unit(3, 2), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        play(lone, 0, Row.MELEE);
        assertEquals(List.of(3), options(lone));
        // p0: 0 cutthroat (hand), 1 cutthroat (board) | p1: 2 (4), 3 (2), 4 (5), 5
        var bonded = Given.state().hand(0, card(CUTTHROAT)).melee(0, card(CUTTHROAT))
                .melee(1, unit(2, 4), unit(3, 2), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(bonded, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(bonded));
        choose(bonded, 2);
        assertEquals(Zone.GRAVEYARD, bonded.zoneOf(2));
    }

    @Test
    void ironFalconInfantryGrowsAloneOnItsRowOrWhenBonded() {
        // p0: 0 infantry, 1 | p1: 2
        var alone = Given.state().hand(0, card(IRON_FALCON_INFANTRY), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(5, alone.power(0));
        // p0: 0 infantry (hand), 1 (melee), 2 infantry (ranged), 3 | p1: 4
        var crowded = Given.state().hand(0, card(IRON_FALCON_INFANTRY)).melee(0, unit(1, 1))
                .ranged(0, card(IRON_FALCON_INFANTRY)).hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(crowded, 0, Row.MELEE);
        assertEquals(5, crowded.power(0), "bonded: boosts although it shares the row");
    }

    @Test
    void caravanVanguardBoostsOnMeleeSpawnsOnRangedAndDoesBothWhenBonded() {
        var melee = Given.state().hand(0, card(CARAVAN_VANGUARD), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(6, melee.power(0));
        assertEquals(1, melee.zoneSize(0, Zone.MELEE));
        var ranged = Given.state().hand(0, card(CARAVAN_VANGUARD), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(3, ranged.power(0));
        assertEquals(2, ranged.zoneSize(0, Zone.RANGED));
        // p0: 0 vanguard (hand), 1 vanguard (ranged), 2 | p1: 3
        var bonded = Given.state().hand(0, card(CARAVAN_VANGUARD)).ranged(0, card(CARAVAN_VANGUARD))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(bonded, 0, Row.MELEE);
        assertEquals(6, bonded.power(0));
        assertEquals(2, bonded.zoneSize(0, Zone.MELEE));
    }

    @Test
    void wagenburgArmorsItsNeighboursWhileItHasArmor() {
        // p0: 0 (1), 1 wagenburg (armor 3), 2 (1) melee, 3, 4 | p1: 5, 6
        var state = Given.state().melee(0, unit(1, 1), card(WAGENBURG), unit(2, 1)).hand(0, unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 3, Row.RANGED);
        assertEquals(List.of(1, 1), List.of(state.armor(0), state.armor(2)));
        state.setArmor(1, 0);
        play(state, 5, Row.MELEE);
        play(state, 4, Row.RANGED);
        assertEquals(List.of(1, 1), List.of(state.armor(0), state.armor(2)), "no armor, no Barricade");
    }

    @Test
    void mantletArmorsUnitsPlayedWhileItIsOnTheMeleeRow() {
        // p0: 0 mantlet (melee, armor 1), 1, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(MANTLET)).hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1))
                .build();
        play(state, 1, Row.RANGED);
        assertEquals(2, state.armor(1), "Barricade: 2 armor");
        play(state, 3, Row.MELEE);
        assertEquals(0, state.armor(3), "only the controller's units");
        state.setArmor(0, 0);
        play(state, 2, Row.RANGED);
        assertEquals(1, state.armor(2));
    }
}
