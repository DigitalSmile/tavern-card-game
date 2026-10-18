package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.leader;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.ALZURS_THUNDER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms reaction, deck-play and leader cards (M2 batch 3).
@Tag("data")
class NorthernRealmsReactionCardsTest {

    @Test
    void tridamAndFaliborStrikeBackWhenBoosted() {
        // p0: 0 tridam, 1 falibor (board), 2 swallow, 3 swallow, 4 | p1: 5 (20) board, 6, 7
        var state = Given.state().melee(0, card(TRIDAM_INFANTRY), card(FALIBOR))
                .hand(0, card(SWALLOW), card(SWALLOW), unit(4, 1)).melee(1, unit(5, 20)).hand(1, unit(6, 1), unit(7, 1))
                .build();
        special(state, 2);
        choose(state, 0);
        assertEquals(19, state.power(5), "Tridam: 1 damage to the only enemy");
        play(state, 6, Row.MELEE);
        special(state, 3);
        choose(state, 1);
        assertTrue(state.power(5) == 13 || state.zoneOf(6) == Zone.GRAVEYARD, "Falibor: 6 damage to a random enemy");
    }

    @Test
    void cavalryAndImmortalsReactToLosingTheirShield() {
        // p0: 0 kaedweni cavalry, 1 immortals (melee), 2 | p1: 3 thunder, 4 thunder, 5
        var state = Given.state().melee(0, card(KAEDWENI_CAVALRY), card(IMMORTALS)).hand(0, unit(2, 1))
                .hand(1, card(ALZURS_THUNDER), card(ALZURS_THUNDER), unit(5, 1)).turnOf(1).build();
        state.addStatus(0, Status.SHIELD);
        state.addStatus(1, Status.SHIELD);
        special(state, 3);
        choose(state, 0);
        assertEquals(6, state.power(0));
        play(state, 2, Row.RANGED);
        assertTrue(state.hasStatus(1, Status.SHIELD));
        special(state, 4);
        choose(state, 1);
        assertEquals(7, state.power(1));
    }

    @Test
    void immortalsRegainTheirShieldAtTurnEnd() {
        var state = Given.state().melee(0, card(IMMORTALS)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void lyrianCavalryAndOnagerReactToOrders() {
        // p0: 0 lyrian cavalry, 1 onager (board), 2 ballista, 3 | p1: 4 (9) board, 5, 6
        var state = Given.state().melee(0, card(LYRIAN_CAVALRY), card(ONAGER)).hand(0, card(BALLISTA), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(5, state.power(0), "Lyrian Cavalry: Ballista has an Order");
        choose(state, 4);
        assertEquals(8, state.power(4));
        play(state, 5, Row.MELEE);
        order(state, 2);
        int enemyPower = state.power(4) + (state.zoneOf(5) == Zone.MELEE ? state.power(5) : 0);
        assertEquals(8, enemyPower, "Onager: 1 damage to a random enemy before the order resolves");
    }

    @Test
    void ildikoGivesZealToNonNeutralUnits() {
        // p0: 0 ildiko (board), 1 ballista, 2 | p1: 3 (5) board, 4
        var state = Given.state().melee(0, card(ILDIKO)).hand(0, card(BALLISTA), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertTrue(state.hasStatus(1, Status.ZEAL));
        assertEquals(0, state.activePlayer(), "the Zealous Ballista's order keeps the turn open");
    }

    @Test
    void dunBannerSummonsItsCopiesWhenBoosted() {
        // p0: 0 dun banner (board), 1 swallow, deck 2 dun banner, 3 | p1: 4
        var state = Given.state().melee(0, card(DUN_BANNER)).hand(0, card(SWALLOW)).deck(0, card(DUN_BANNER), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertEquals(Zone.DECK, state.zoneOf(3));
    }

    @Test
    void knighthoodPlaysAKnightAndBoostsItPerKnight() {
        // p0: 0 knighthood, 1, deck 2 (not a Knight), 3 kaedweni knight (Human, Soldier, Knight) | p1: 4
        var state = Given.state().hand(0, card(KNIGHTHOOD), unit(1, 1)).deck(0, unit(2, 2), card(KAEDWENI_KNIGHT))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(9, state.power(3), "5 + 3 own Deploy + 1 for the one Knight");
    }

    @Test
    void shieldwallAndInspiredZealLeaders() {
        var state = Given.state().leader(0, card(SHIELDWALL)).melee(0, card(BALLISTA)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        state.setCharges(state.leaderInstance(0), 3);
        leader(state);
        choose(state, 0);
        assertEquals(6, state.power(0));
        assertTrue(state.hasStatus(0, Status.SHIELD));
        assertEquals(2, state.charges(state.leaderInstance(0)));

        var zeal = Given.state().leader(0, card(INSPIRED_ZEAL)).melee(0, card(BALLISTA)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        zeal.setCharges(zeal.leaderInstance(0), 3);
        leader(zeal);
        choose(zeal, 0);
        assertTrue(zeal.hasStatus(0, Status.ZEAL), "Ballista is not Neutral");
    }

    @Test
    void engineeringSolutionBoostsAndShields() {
        var state = Given.state().melee(0, card(ENGINEERING_SOLUTION), unit(1, 2)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(6, state.power(1));
        assertTrue(state.hasStatus(1, Status.SHIELD));
    }
}
