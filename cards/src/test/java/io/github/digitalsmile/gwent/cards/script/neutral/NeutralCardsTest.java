package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Given/when/then per card. Ids: player 0's cards in the order added, then player 1's.
@Tag("data")
class NeutralCardsTest {

    @Test
    void geraltDestroysAnEnemyWithNineOrMorePower() {
        // p0: 0 geralt, 1 | p1: 2 (9), 3 (8), 4
        var state = Given.state().hand(0, card(GERALT_OF_RIVIA), unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 8)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void yenneferDamagesEveryHighestEnemyEachTurn() {
        // p0: 0 yennefer, 1, 2 | p1: 3 (5), 4 (5), 5 (2), 6, 7
        var state = Given.state().hand(0, card(YENNEFER_CONJURER), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 2)).hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(4, 4, 2), List.of(state.power(3), state.power(4), state.power(5)));
        assertFalse(canUseOrder(state, 0), "cooldown 1");
    }

    @Test
    void cyprianBanishesAUnitWithFourOrLessPower() {
        var state = Given.state().hand(0, card(CYPRIAN_WILEY), unit(1, 1))
                .melee(1, unit(2, 4), unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
    }

    @Test
    void gaunterDoomsThenDestroysTheDoomed() {
        // p0: 0 gaunter, 1, 2 | p1: 3, 4, 5
        var state = Given.state().hand(0, card(GAUNTER_ODIMM), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.DOOMED));
        play(state, 4, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(Zone.BANISHED, state.zoneOf(3), "Doomed units are banished when destroyed");
    }

    @Test
    void wolfPackCountsTheOtherAlliesOnItsRow() {
        var state = Given.state().melee(0, unit(1, 1), unit(2, 1)).ranged(0, unit(3, 1))
                .hand(0, card(WOLF_PACK), unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 3, Row.MELEE);
        assertEquals(3, state.power(3));
    }

    @Test
    void dorregarayLocksAUnit() {
        var state = Given.state().hand(0, card(DORREGARAY_OF_VOLE), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void watchmanHasAShieldAndGivesOneOnce() {
        // p0: 0 (3) on board, 1 watchman, 2, 3 | p1: 4, 5
        var state = Given.state().melee(0, unit(1, 3)).hand(0, card(WATCHMAN), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertTrue(state.hasStatus(1, Status.SHIELD));
        play(state, 4, Row.MELEE);
        order(state, 1);
        choose(state, 0);
        assertTrue(state.hasStatus(0, Status.SHIELD));
        assertFalse(canUseOrder(state, 1));
    }

    @Test
    void scoutMovesAUnitToItsOtherRow() {
        var state = Given.state().hand(0, card(SCOUT), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void saerQuanDamagesByTheNumberOfOwnUnits() {
        var state = Given.state().melee(0, unit(1, 1), unit(2, 1)).hand(0, card(SAER_QUAN), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 2, Row.RANGED);
        choose(state, 4);
        assertEquals(6, state.power(4), "3 units including Saer'Qu'an");
    }

    @Test
    void tremorsAndTalismanHitEveryUnitOfOneSide() {
        // p0: 0 tremors, 1 talisman, 2 (2) | p1: 3 (2), 4 (1), 5
        var state = Given.state().hand(0, card(STAMMELFORDS_TREMORS), card(BONE_TALISMAN)).melee(0, unit(2, 2))
                .melee(1, unit(3, 2), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        assertEquals(1, state.power(3));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
        play(state, 5, Row.MELEE);
        special(state, 1);
        assertEquals(3, state.power(2));
    }

    @Test
    void thunderRockslideAndMissileDamage() {
        // p0: 0 thunder, 1 rockslide, 2 missile, 3 | p1: 4 (20, armor 3), 5, 6, 7
        var state = Given.state().hand(0, card(ALZURS_THUNDER), card(BEKKERS_ROCKSLIDE), card(PIERCING_MISSILE),
                unit(3, 1)).melee(1, unit(4, 20)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        state.setArmor(4, 3);
        special(state, 0);
        choose(state, 4);
        assertEquals(List.of(0, 18), List.of(state.armor(4), state.power(4)));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 4);
        assertEquals(10, state.power(4));
        play(state, 6, Row.MELEE);
        state.setArmor(4, 5);
        special(state, 2);
        choose(state, 4);
        assertEquals(List.of(5, 6), List.of(state.armor(4), state.power(4)), "ignores armor");
    }

    @Test
    void swallowPactAndWillOTheWisp() {
        // p0: 0 swallow, 1 pact, 2 wisp, 3 (2) | p1: 4 (5), 5, 6, 7
        var state = Given.state().hand(0, card(SWALLOW), card(PACT), card(WILL_O_THE_WISP)).melee(0, unit(3, 2))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(8, state.power(3));
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 4);
        assertEquals(11, state.power(4));
        assertTrue(state.hasStatus(4, Status.DOOMED));
        play(state, 6, Row.MELEE);
        special(state, 2);
        assertEquals(List.of(4), options(state));
        choose(state, 4);
        assertEquals(Zone.BANISHED, state.zoneOf(4));
    }

    @Test
    void shacklesWolfsbaneAndSpores() {
        // p0: 0 shackles, 1 wolfsbane, 2 spores | p1: 3 (9), 4, 5, 6
        var state = Given.state().hand(0, card(DIMERITIUM_SHACKLES), card(WOLFSBANE), card(SPORES))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.LOCK));
        assertEquals(6, state.power(3));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(1, state.power(3));
        play(state, 5, Row.MELEE);
        special(state, 2);
        choose(state, 3);
        assertEquals(9, state.power(3), "reset to base power");
    }
}
