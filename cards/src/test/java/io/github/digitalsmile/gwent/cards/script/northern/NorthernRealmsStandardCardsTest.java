package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.LEO;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.WITCHER_STUDENT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REDANIAN_ELITE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 batch 5 (existing primitives).
@Tag("data")
class NorthernRealmsStandardCardsTest {

    private static List<Integer> powers(GameState state, int... ids) {
        return Arrays.stream(ids).map(state::power).boxed().toList();
    }

    @Test
    void poorFuckingInfantryIsFlankedAndBondedCopiesGrow() {
        var state = Given.state().hand(0, card(POOR_FUCKING_INFANTRY)).melee(0, card(POOR_FUCKING_INFANTRY))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        var row = Arrays.stream(state.cards(0, Zone.MELEE)).map(id -> state.def(id).id()).boxed().toList();
        assertEquals(List.of(POOR_FUCKING_INFANTRY, LEFT_FUCKING_FLANK, POOR_FUCKING_INFANTRY, RIGHT_FUCKING_FLANK), row);
        assertEquals(7, state.power(0));
        assertTrue(state.hasStatus(state.cardAt(0, Zone.MELEE, 1), Status.DOOMED));
    }

    @Test
    void damnedSorceressStripsShields() {
        var state = Given.state().hand(0, card(DAMNED_SORCERESS), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.SHIELD));
        assertEquals(6, state.power(0));
    }

    @Test
    void lyrianScythemanCountsBoostedUnitsOnItsRow() {
        var state = Given.state().hand(0, card(LYRIAN_SCYTHEMAN)).melee(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setPower(1, 3);
        play(state, 0, Row.MELEE);
        assertEquals(6, state.power(0));
    }

    @Test
    void cintrianRoyalGuardCountsItsBrothers() {
        var state = Given.state().hand(0, card(CINTRIAN_ROYAL_GUARD)).melee(0, card(CINTRIAN_ROYAL_GUARD))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(8, state.power(0));
    }

    @Test
    void madChargeArmorsAndGivesKnightsVitality() {
        var state = Given.state().hand(0, card(MAD_CHARGE)).melee(0, card(KAEDWENI_KNIGHT)).hand(1, unit(2, 1)).build();
        int base = state.power(1);
        special(state, 0);
        choose(state, 1);
        assertEquals(base + 5 + 1, state.power(1), "Vitality ticked once at the end of the turn");
        assertEquals(2, state.armor(1));
    }

    @Test
    void kerackCityGuardGrowsWhileItsOrderIsUnused() {
        // p0: 0 guard (melee), 1, 2 | p1: 3 (5) melee, 4, 5
        var state = Given.state().melee(0, card(KERACK_CITY_GUARD)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        play(state, 1, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(4, state.power(0));
        play(state, 4, Row.RANGED);
        order(state, 0);
        choose(state, 3);
        assertEquals(Zone.RANGED, state.zoneOf(3));
        play(state, 2, Row.RANGED);
        assertEquals(4, state.power(0), "the Order was used");
    }

    @Test
    void targetPracticeSpawnsAStudentNextToWitchers() {
        var state = Given.state().hand(0, card(TARGET_PRACTICE)).melee(0, card(LEO)).hand(1, unit(2, 1)).build();
        special(state, 0);
        choose(state, 1);
        assertEquals(8, state.power(1));
        assertEquals(WITCHER_STUDENT, state.def(state.cardAt(0, Zone.MELEE, 1)).id());
    }

    @Test
    void vesDamagesAndGivesZeal() {
        // p0: 0 ves, 1 (1) melee, 2 | p1: 3 (5) melee, 4, 5
        var state = Given.state().hand(0, card(VES)).melee(0, unit(1, 1)).hand(0, unit(2, 1)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(3, state.power(3));
        play(state, 4, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertTrue(state.hasStatus(1, Status.ZEAL));
    }

    @Test
    void dethmoldBoostsAlliedMages() {
        // p0: 0 dethmold (melee), 1 dethmold (melee: a Mage), 2 | p1: 3
        var state = Given.state().melee(0, card(DETHMOLD), card(DETHMOLD)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(7, 7), powers(state, 0, 1));
    }

    @Test
    void princeStennisBoostsOneOrFour() {
        var melee = Given.state().hand(0, card(PRINCE_STENNIS)).melee(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 1);
        assertEquals(5, melee.power(1));
        var ranged = Given.state().hand(0, card(PRINCE_STENNIS)).melee(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 1);
        choose(ranged, 2);
        assertTrue(ranged.pendingChoice().isEmpty(), "no third ally");
        assertEquals(List.of(2, 2), powers(ranged, 1, 2));
    }

    @Test
    void vincentMeisSetsAnUnboostedEnemyToOne() {
        var state = Given.state().hand(0, card(VINCENT_MEIS), unit(1, 1)).melee(1, unit(2, 9), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        state.setPower(3, 5);
        play(state, 0, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(1, state.power(2));
    }

    @Test
    void blackRaylaHitsHarderWhenInspired() {
        var state = Given.state().melee(0, card(BLACK_RAYLA)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        state.setPower(0, 7);
        order(state, 0);
        choose(state, 2);
        assertEquals(7, state.power(2));
    }

    @Test
    void annaStrengerBoostsRightOrBothSides() {
        var plain = Given.state().melee(0, unit(1, 1), card(ANNA_STRENGER), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(plain, 3, Row.RANGED);
        assertEquals(List.of(1, 2), powers(plain, 0, 2));
        var inspired = Given.state().melee(0, unit(1, 1), card(ANNA_STRENGER), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        inspired.setPower(1, 6);
        play(inspired, 3, Row.RANGED);
        assertEquals(List.of(2, 2), powers(inspired, 0, 2));
    }

    @Test
    void kingRoegnerFeedsOnShields() {
        var state = Given.state().hand(0, card(KING_ROEGNER)).melee(0, unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.addStatus(1, Status.SHIELD);
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        assertEquals(10, state.power(0));
        assertFalse(state.hasStatus(2, Status.SHIELD));
    }

    @Test
    void princeAnseisDamagesOrDuelsWhenInspired() {
        var plain = Given.state().melee(0, card(PRINCE_ANSEIS)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        plain.setCharges(0, 1);
        order(plain, 0);
        choose(plain, 2);
        assertEquals(5, plain.power(2));
        var inspired = Given.state().melee(0, card(PRINCE_ANSEIS)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        inspired.setCharges(0, 1);
        inspired.setPower(0, 10);
        order(inspired, 0);
        choose(inspired, 2);
        assertEquals(Zone.GRAVEYARD, inspired.zoneOf(2));
    }

    @Test
    void vissegerdGainsChargesPerBoostedAlly() {
        var state = Given.state().hand(0, card(VISSEGERD)).melee(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setPower(1, 4);
        state.setPower(2, 4);
        play(state, 0, Row.MELEE);
        assertEquals(3, state.charges(0));
    }

    @Test
    void coodcoodakPurifiesItsNeighbours() {
        var state = Given.state().melee(0, unit(1, 1), card(COODCOODAK)).hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setCharges(1, 1);
        state.addStatus(0, Status.LOCK);
        order(state, 1);
        assertFalse(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void philippaRainsFourThreeTwoOne() {
        var state = Given.state().hand(0, card(PHILIPPA_BLIND_FURY)).melee(1, unit(2, 20)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(10, state.power(1));
    }

    @Test
    void voymirBoostsAndArmorsEveryCopy() {
        var state = Given.state().hand(0, card(VOYMIR)).melee(0, card(REDANIAN_ELITE), card(REDANIAN_ELITE))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(List.of(2, 2), powers(state, 1, 2));
        assertEquals(List.of(4, 4), List.of(state.armor(1), state.armor(2)));
    }

    @Test
    void warElephantTramplesItsNeighbours() {
        var state = Given.state().melee(0, unit(1, 5), card(WAR_ELEPHANT), unit(2, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        assertEquals(List.of(1, 16, 1), powers(state, 0, 1, 2));
        assertFalse(canUseOrder(state, 1), "Cooldown: 6");
    }

    @Test
    void warElephantWithACrewOnlyGrows() {
        var state = Given.state().melee(0, card(REDANIAN_ELITE), card(WAR_ELEPHANT), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        assertEquals(List.of(1, 16, 1), powers(state, 0, 1, 2));
    }

    @Test
    void egmundBoostsTheRightUnitWhileItsOrderIsUnused() {
        var state = Given.state().melee(0, card(EGMUND), unit(1, 1)).hand(0, unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        play(state, 2, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(2, state.power(1));
        play(state, 5, Row.RANGED);
        order(state, 0);
        choose(state, 4);
        assertEquals(6, state.power(4));
    }

    @Test
    void coenSharesHisBoostWithEqualUnits() {
        var state = Given.state().melee(0, card(COEN), unit(1, 5), unit(2, 4)).hand(0, unit(3, 1)).hand(1, unit(4, 1))
                .build();
        state.setCharges(0, 1);
        state.setPower(0, 5);
        order(state, 0);
        assertEquals(List.of(8, 4), powers(state, 1, 2));
    }

    @Test
    void thalerMakesBothPlayersDraw() {
        var state = Given.state().melee(0, card(THALER)).hand(0, unit(1, 1)).deck(0, unit(2, 1))
                .hand(1, unit(3, 1)).deck(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(Zone.HAND, Zone.HAND), List.of(state.zoneOf(2), state.zoneOf(4)));
    }
}
