package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_DEFENDER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCrimsonCurseCards.DRYAD_FLEDGLING;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelThronebreakerCards.*;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Thronebreaker set (ADR 0112). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class ScoiataelThronebreakerCardsTest {

    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();
    private static final int OWN_RANGED = new RowRef(0, Row.RANGED).code();

    @Test
    void deadeyeAmbushSpawnsAnElvenDeadeyeOnAnAlliedRow() {
        // p0: 0 | p1: 1; the Deadeye is the last instance
        var state = Given.state().leader(0, card(DEADEYE_AMBUSH)).hand(0, unit(0, 1)).hand(1, unit(1, 1)).build();
        state.setCharges(state.leaderInstance(0), 3);
        leader(state);
        assertEquals(List.of(OWN_MELEE, OWN_RANGED), options(state), "an allied row");
        choose(state, OWN_RANGED);
        int deadeye = state.instanceCount() - 1;
        assertEquals(ELVEN_DEADEYE, state.def(deadeye).id());
        assertEquals(Zone.RANGED, state.zoneOf(deadeye));
        assertEquals(0, state.sideOf(deadeye));
        assertEquals(2, state.charges(state.leaderInstance(0)));
    }

    @Test
    void gaborZigrinGainsResilienceOrImmunityByRowAndGrowsWithDwarves() {
        // p0: 0 gabor, 1 guard | p1: 2, 3
        var melee = Given.state().hand(0, card(GABOR_ZIGRIN), card(MAHAKAM_GUARD)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.hasStatus(0, Status.RESILIENCE));
        assertFalse(melee.hasStatus(0, Status.IMMUNITY));
        play(melee, 2, Row.MELEE);
        play(melee, 1, Row.MELEE);
        assertEquals(card(GABOR_ZIGRIN).power() + 1, melee.power(0), "a Dwarf played");

        // p0: 0 gabor | p1: 1
        var ranged = Given.state().hand(0, card(GABOR_ZIGRIN)).hand(1, unit(1, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.hasStatus(0, Status.IMMUNITY));
        assertFalse(ranged.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void barnabasBeckenbauerBoostsAnElfADwarfAndADryad() {
        // p0: 0 brigade, 1 deadeye, 2 defender, 3 fledgling melee, 4 barnabas | p1: 5
        var state = Given.state().melee(0, card(VRIHEDD_BRIGADE), card(ELVEN_DEADEYE), card(MAHAKAM_DEFENDER),
                card(DRYAD_FLEDGLING)).hand(0, card(BARNABAS_BECKENBAUER)).hand(1, unit(5, 1)).build();
        play(state, 4, Row.RANGED);
        assertEquals(List.of(0, 1), options(state), "an Elf");
        choose(state, 1);
        assertEquals(List.of(2), options(state), "a Dwarf");
        choose(state, 2);
        assertEquals(List.of(3), options(state), "a Dryad");
        choose(state, 3);
        assertEquals(card(VRIHEDD_BRIGADE).power(), state.power(0));
        assertEquals(card(ELVEN_DEADEYE).power() + 3, state.power(1));
        assertEquals(card(MAHAKAM_DEFENDER).power() + 3, state.power(2));
        assertEquals(card(DRYAD_FLEDGLING).power() + 1 + 3, state.power(3), "its Harmony saw a Gnome first");
        assertEquals(List.of(), state.remembered(4), "forgotten after the last pick");
    }

    @Test
    void barnabasBeckenbauerSkipsAMissingCategory() {
        // p0: 0 defender melee, 1 barnabas | p1: 2
        var state = Given.state().melee(0, card(MAHAKAM_DEFENDER)).hand(0, card(BARNABAS_BECKENBAUER))
                .hand(1, unit(2, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(List.of(0), options(state), "no Elf: the Dwarf question");
        choose(state, 0);
        assertTrue(state.pendingChoice().isEmpty(), "no Dryad");
        assertEquals(card(MAHAKAM_DEFENDER).power() + 3, state.power(0));
    }
}
