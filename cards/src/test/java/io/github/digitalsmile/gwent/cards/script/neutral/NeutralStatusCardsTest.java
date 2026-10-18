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

/// Neutral cards of M2 batch 2: timers, turn-end abilities, multi-target, Purify, Veil, Bleeding,
/// Resilience. Ids: player 0's cards in the order added, then player 1's.
@Tag("data")
class NeutralStatusCardsTest {

    @Test
    void ciriDrawsWhenHerTimerRunsOut() {
        // p0: 0 ciri, 1..4 hand, deck 5 | p1: 6..9
        var state = Given.state().hand(0, card(CIRI_DASH), unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1))
                .deck(0, unit(5, 1)).hand(1, unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1)).build();
        play(state, 0, Row.MELEE);
        for (int turn = 0; turn < 3; turn++) {
            play(state, 6 + turn, Row.MELEE);
            assertEquals(Zone.DECK, state.zoneOf(5));
            play(state, 1 + turn, Row.MELEE);
        }
        assertEquals(Zone.HAND, state.zoneOf(5), "Timer 4: the 4th own turn end draws");
    }

    @Test
    void geraltAardDamagesThreeAndPushesThemToRanged() {
        // p0: 0 aard, 1 | p1: 2, 3 (5), 4 (1), 5 (5) melee, 6
        var state = Given.state().hand(0, card(GERALT_AARD), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 1), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        assertEquals(List.of(4, 5), options(state));
        choose(state, 4);
        assertEquals(List.of(Zone.RANGED, Zone.GRAVEYARD, Zone.RANGED, Zone.MELEE),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
        assertEquals(3, state.power(2));
    }

    @Test
    void geraltAardDoesNothingFromTheRangedRow() {
        var state = Given.state().hand(0, card(GERALT_AARD), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(state.pendingChoice().isEmpty());
    }

    @Test
    void olgierdHealsHimself() {
        var state = Given.state().melee(0, card(OLGIERD_VON_EVEREC)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, -1);
        state.setPower(0, 3);
        order(state, 0);
        assertEquals(8, state.power(0));
        assertFalse(canUseOrder(state, 0), "cooldown 1");
    }

    @Test
    void francisBoostsTheWeakestUnitInHand() {
        // p0: 0 francis (board), 1 (3), 2 (1), 3 (1) | p1: 4
        var state = Given.state().melee(0, card(FRANCIS_BEDLAM)).hand(0, unit(1, 3), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(2, 1), List.of(state.power(2), state.power(3)), "first of the tied lowest");
    }

    @Test
    void pellarAndSiegfriedPurify() {
        // p0: 0 pellar, 1 siegfried, 2 (board) | p1: 3 (board), 4, 5
        var state = Given.state().hand(0, card(PELLAR), card(SIEGFRIED_OF_DENESLE)).melee(0, unit(2, 2))
                .melee(1, unit(3, 3)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.addStatus(3, Status.LOCK);
        state.addStatus(2, Status.DOOMED);
        state.setVitality(3, -2);
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(List.of(0, 0), List.of(state.statuses(3), state.vitality(3)));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(0, state.statuses(2), "Siegfried purifies every other unit");
    }

    @Test
    void marleneGainsResilienceOnlyOnceSheIsNoLongerDoomed() {
        // p0: 0 marlene (board), 1, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(MARLENE_DE_TRASTAMARA)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(0, Status.DOOMED);
        order(state, 0);
        assertFalse(state.hasStatus(0, Status.RESILIENCE), "still Doomed: the order is wasted");

        var purified = Given.state().melee(0, card(MARLENE_DE_TRASTAMARA)).hand(0, unit(1, 1)).hand(1, unit(2, 1))
                .build();
        purified.setCharges(0, 1);
        order(purified, 0);
        assertTrue(purified.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void fortuneTellerDoomsFromMeleeAndVeilsFromRanged() {
        var melee = Given.state().hand(0, card(FORTUNE_TELLER), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertTrue(melee.hasStatus(2, Status.DOOMED));
        var ranged = Given.state().hand(0, card(FORTUNE_TELLER), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 2);
        assertTrue(ranged.hasStatus(2, Status.VEIL));
    }

    @Test
    void hailstormAndVenomHitSeveralEnemies() {
        // p0: 0 hailstorm, 1 venom, 2 | p1: 3, 4 (4 each), 5, 6
        var state = Given.state().hand(0, card(MERIGOLDS_HAILSTORM), card(MANTICORE_VENOM), unit(2, 1))
                .melee(1, unit(3, 4), unit(4, 4)).hand(1, unit(5, 1), unit(6, 1)).build();
        special(state, 0);
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(2, 2), List.of(state.power(3), state.power(4)));
        assertTrue(state.pendingChoice().isEmpty(), "only two enemies for five picks");
        play(state, 5, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        choose(state, 4);
        choose(state, 5);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD, Zone.GRAVEYARD),
                List.of(state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
    }

    @Test
    void bombThawAndAleUseVeilAndLock() {
        // p0: 0 bomb, 1 thaw, 2 ale, 3 (2) board | p1: 4 (9), 5, 6, 7
        var state = Given.state().hand(0, card(DIMERITIUM_BOMB), card(THAW), card(MAHAKAM_ALE)).melee(0, unit(3, 2))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        special(state, 0);
        choose(state, 4);
        assertEquals(5, state.power(4));
        assertTrue(state.hasStatus(4, Status.VEIL));
        play(state, 5, Row.MELEE);
        state.addStatus(3, Status.LOCK);
        special(state, 2);
        choose(state, 3);
        assertEquals(7, state.power(3));
        assertFalse(state.hasStatus(3, Status.LOCK));
        play(state, 6, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(12, state.power(3));
        assertTrue(state.hasStatus(3, Status.VEIL));
    }

    @Test
    void compressionCrowsEyeFrothMoonDustAndThirst() {
        // p0: 0 compression, 1 crow's eye, 2 froth, 3 moon dust, 4 thirst, 5 6 7 (2) board
        // p1: 8 (9) board, 9..13
        var state = Given.state().hand(0, card(ARTEFACT_COMPRESSION), card(CROWS_EYE), card(GOLDEN_FROTH),
                        card(MOON_DUST), card(UNDYING_THIRST)).melee(0, unit(5, 2), unit(6, 2), unit(7, 2))
                .melee(1, unit(8, 9)).hand(1, unit(9, 1), unit(10, 1), unit(11, 1), unit(12, 1), unit(13, 1)).build();
        state.setPower(8, 15);
        special(state, 0);
        choose(state, 8);
        assertEquals(9, state.power(8));
        assertTrue(state.hasStatus(8, Status.LOCK));
        play(state, 9, Row.MELEE);

        state.addStatus(5, Status.DOOMED);
        special(state, 1);
        choose(state, 5);
        assertEquals(6, state.power(5));
        assertFalse(state.hasStatus(5, Status.DOOMED));
        play(state, 10, Row.MELEE);

        special(state, 2);
        choose(state, 6);
        assertEquals(List.of(8, 4, 4), List.of(state.power(5), state.power(6), state.power(7)));
        play(state, 11, Row.MELEE);

        special(state, 3);
        choose(state, 8);
        assertFalse(state.hasStatus(8, Status.LOCK));
        assertEquals(5, state.power(8));
        play(state, 12, Row.MELEE);

        special(state, 4);
        choose(state, 8);
        assertEquals(-6, state.vitality(8));
    }
}
