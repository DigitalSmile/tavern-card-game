package io.github.digitalsmile.gwent.cards.script.nilfgaard;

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
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.DIMERITIUM_SHACKLES;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard reaction, deck-play and leader cards (M2 batch 3).
@Tag("data")
class NilfgaardReactionCardsTest {

    @Test
    void thirstyDameGrowsWhenEnemiesGainStatuses() {
        // p0: 0 dame (board), 1 shackles, 2 | p1: 3 (9) board, 4
        var state = Given.state().melee(0, card(THIRSTY_DAME)).hand(0, card(DIMERITIUM_SHACKLES), unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        special(state, 1);
        choose(state, 3);
        assertEquals(5, state.power(0));
    }

    @Test
    void seditiousAristocratsCountSpies() {
        // p0: 0 aristocrats, 1 emissary, 2 | p1: 3 spy (board), 4 (board), 5
        var state = Given.state().hand(0, card(SEDITIOUS_ARISTOCRATS), card(EMISSARY), unit(2, 1))
                .melee(1, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.addStatus(3, Status.SPYING);
        play(state, 0, Row.MELEE);
        assertEquals(5, state.power(0));
        play(state, 5, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(6, state.power(0), "the Emissary gained Spying on the enemy side");
    }

    @Test
    void cahirCopiesEnemyBoostsDuringHisTurnFromTheMeleeRow() {
        // p0: 0 cahir (melee), 1 swallow, 2 | p1: 3 (2) board, 4
        var state = Given.state().melee(0, card(CAHIR_DYFFRYN)).hand(0, card(SWALLOW), unit(2, 1))
                .melee(1, unit(3, 2)).hand(1, unit(4, 1)).build();
        special(state, 1);
        choose(state, 3);
        assertEquals(13, state.power(0));
    }

    @Test
    void recruitPlaysABronzeSoldierThenShufflesItselfAway() {
        // p0: 0 recruit (board), 1, deck 2 alba (bronze Soldier), 3 (not a Soldier) | p1: 4 (3) board, 5
        var state = Given.state().melee(0, card(RECRUIT)).hand(0, unit(1, 1)).deck(0, card(ALBA_ARMORED_CAVALRY), unit(3, 1))
                .melee(1, unit(4, 3)).hand(1, unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        choose(state, 4);
        assertTrue(state.hasStatus(4, Status.LOCK), "Alba's Deploy (Melee) ran");
        assertEquals(Zone.DECK, state.zoneOf(0));
    }

    @Test
    void imprisonmentAndCollarLockAndDamage() {
        // p0: 0 collar (melee), 1 | p1: 2 (9), 3 (9) board, 4 | leader p0 imprisonment
        var state = Given.state().leader(0, card(IMPRISONMENT)).melee(0, card(COLLAR)).hand(0, unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 9)).hand(1, unit(4, 1)).build();
        state.setCharges(state.leaderInstance(0), 2);
        state.setCharges(0, 1);
        leader(state);
        choose(state, 2);
        order(state, 0);
        choose(state, 3);
        assertEquals(List.of(6, 6), List.of(state.power(2), state.power(3)));
        assertTrue(state.hasStatus(2, Status.LOCK) && state.hasStatus(3, Status.LOCK));
    }
}
