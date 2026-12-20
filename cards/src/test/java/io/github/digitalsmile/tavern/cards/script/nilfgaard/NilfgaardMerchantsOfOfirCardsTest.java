package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_SHACKLES;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardMerchantsOfOfirCards] (the Merchants of Ofir set, ADR 0033). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class NilfgaardMerchantsOfOfirCardsTest {

    @Test
    void vincentDestroysAnEnemyWithAStatus() {
        var state = Given.state().hand(0, card(VINCENT_VAN_MOORLEHEM), unit(1, 1)).melee(1, unit(2, 9), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        state.addStatus(3, Status.SHIELD);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3), "destroy is not damage: the Shield does not help");
    }

    @Test
    void cupbearerPoisonsFromMeleeAndPurifiesFromRanged() {
        // p0: 0 cupbearer, 1 | p1: 2 (9) locked, 3
        var melee = Given.state().hand(0, card(VAN_MOORLEHEMS_CUPBEARER), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertTrue(melee.hasStatus(2, Status.POISON));
        var ranged = Given.state().hand(0, card(VAN_MOORLEHEMS_CUPBEARER), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        ranged.addStatus(2, Status.LOCK);
        play(ranged, 0, Row.RANGED);
        choose(ranged, 2);
        assertFalse(ranged.hasStatus(2, Status.LOCK));
    }

    @Test
    void philippeEscalatesWithTheTargetsStatuses() {
        // p0: 0 philippe (melee), 1 | p1: 2 plain, 3 one status, 4 two statuses, 5
        var state = Given.state().melee(0, card(PHILIPPE_VAN_MOORLEHEM)).hand(0, unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 9), unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, -1);
        state.addStatus(3, Status.SHIELD);
        state.addStatus(4, Status.SHIELD);
        state.addStatus(4, Status.VEIL);
        order(state, 0);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.DOOMED));
        for (int target : List.of(3, 4)) {
            var fresh = Given.state().melee(0, card(PHILIPPE_VAN_MOORLEHEM)).hand(0, unit(1, 1))
                    .melee(1, unit(2, 9), unit(3, 9), unit(4, 9)).hand(1, unit(5, 1)).build();
            fresh.setCharges(0, -1);
            fresh.addStatus(3, Status.SHIELD);
            fresh.addStatus(4, Status.SHIELD);
            fresh.addStatus(4, Status.LOCK);
            order(fresh, 0);
            choose(fresh, target);
            assertTrue(fresh.hasStatus(target, target == 3 ? Status.LOCK : Status.POISON));
        }
    }

    @Test
    void huntingPackCallsItsCopiesWhenAnEnemyHasAStatus() {
        var state = Given.state().hand(0, card(HUNTING_PACK)).deck(0, card(HUNTING_PACK), card(HUNTING_PACK))
                .melee(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.addStatus(3, Status.LOCK);
        play(state, 0, Row.MELEE);
        assertEquals(3, state.zoneSize(0, Zone.MELEE));
    }

    @Test
    void masqueradeBallProgressesWithAristocratsOnYourSide() {
        // p0: 0 ball, 1 dame, 2 | p1: 3 (9) melee, 4, 5
        var state = Given.state().hand(0, card(MASQUERADE_BALL), card(THIRSTY_DAME), unit(2, 1)).melee(1, unit(3, 9))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(THIRSTY_DAME, state.def(state.cardAt(0, Zone.RANGED, 1)).id(), "Prologue on this row");
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(1, state.counter(0));
        choose(state, Row.MELEE.ordinal());
        int fangs = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(FANGS_OF_THE_EMPIRE, state.def(fangs).id(), "Chapter 1: Spawn and play");
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.POISON));
    }

    @Test
    void vanMoorlehemServantCopiesStatusesBetweenEnemies() {
        // p0: 0 servant, 1 | p1: 2 (shield, lock) melee, 3 melee, 4
        var state = Given.state().hand(0, card(VAN_MOORLEHEM_SERVANT), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.addStatus(2, Status.SHIELD);
        state.addStatus(2, Status.LOCK);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.SHIELD) && state.hasStatus(3, Status.LOCK));
        assertEquals(5, state.power(0), "3 + 2 statuses");
    }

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
