package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 batch 2. Ids: player 0's cards in the order added, then player 1's.
@Tag("data")
class NilfgaardStatusCardsTest {

    @Test
    void imperaBrigadeHitsSpiesOnTheOppositeRowOnly() {
        // p0: 0 brigade, 1 | p1: 2 spy (melee), 3 (melee), 4 spy (ranged), 5
        var state = Given.state().hand(0, card(IMPERA_BRIGADE), unit(1, 1))
                .melee(1, unit(2, 3), unit(3, 3)).ranged(1, unit(4, 3)).hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.SPYING);
        state.addStatus(4, Status.SPYING);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3, 3), List.of(state.power(2), state.power(3), state.power(4)));
    }

    @Test
    void emissarySpiesAndBoostsOneOfItsPlayersUnits() {
        // p0: 0 emissary, 1, 2 (2) board | p1: 3 (4) board, 4
        var state = Given.state().hand(0, card(EMISSARY), unit(1, 1)).melee(0, unit(2, 2))
                .melee(1, unit(3, 4)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(1, state.sideOf(0));
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(9, state.power(2));
        assertEquals(5, state.score(1));
    }

    @Test
    void masterOfDisguiseGrowsWhileAnEnemyIsLocked() {
        // p0: 0 master (board), 1, 2 | p1: 3 board, 4, 5
        var state = Given.state().melee(0, card(MASTER_OF_DISGUISE)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 3)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(0));
        state.addStatus(3, Status.LOCK);
        play(state, 4, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(5, state.power(0));
    }

    @Test
    void vanMoorlehemHunterBleedsFromMeleeAndLocksFromRanged() {
        var melee = Given.state().hand(0, card(VAN_MOORLEHEM_HUNTER), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertEquals(-2, melee.vitality(2));
        var ranged = Given.state().hand(0, card(VAN_MOORLEHEM_HUNTER), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 2);
        assertTrue(ranged.hasStatus(2, Status.LOCK));
    }
}
