package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.instancesOf;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.WOLF_PACK;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_BRIGADE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael base set's specials.
/// Ids: player 0's cards in the order added, then player 1's; created cards follow.
/// Mahakam Defender stands in for "a Dwarf".
@Tag("data")
class ScoiataelBaseSetSpecialsTest {

    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();

    @Test
    void moranaRunestoneCreatesAndPlaysABronzeScoiataelCard() {
        // p0: 0 runestone, 1 | p1: 2 (5) melee, 3; 4 the created card
        var state = Given.state().hand(0, card(MORANA_RUNESTONE), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        special(state, 0);
        var offers = options(state);
        assertEquals(3, offers.size());
        for (int cardId : offers) {
            assertEquals(Faction.SCOIATAEL, card(cardId).faction());
            assertEquals(CardColor.BRONZE, card(cardId).color());
        }
        int picked = offers.getFirst();
        choose(state, picked);
        while (state.pendingChoice().isPresent()) {
            choose(state, options(state).getFirst());
        }
        var created = instancesOf(state, picked);
        assertFalse(created.isEmpty(), "a new instance of the pick");
        int first = created.getFirst();
        assertTrue(state.zoneOf(first).isRow() || state.zoneOf(first) == Zone.GRAVEYARD, "played");
    }

    @Test
    void isengrimsCouncilOffersADwarfADryadAndAnElfFromTheDeckThenPlaysOneBoosted() {
        // p0: 0 council, 1; deck 2 defender, 3 braenn, 4 brigade, 5 | p1: 6, 7 (5) melee
        var state = Given.state().hand(0, card(ISENGRIMS_COUNCIL), unit(1, 1))
                .deck(0, card(MAHAKAM_DEFENDER), card(BRAENN), card(VRIHEDD_BRIGADE), unit(5, 1))
                .hand(1, unit(6, 1)).melee(1, unit(7, 5)).build();
        special(state, 0);
        assertEquals(List.of(2, 3, 4), options(state), "a Dwarf, a Dryad and an Elf");
        choose(state, 3);
        choose(state, OWN_MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(7, state.power(3), "boosted by 2");
        assertEquals(List.of(), state.remembered(0), "forgotten");

        // p0: 0 council, 1; deck 2 defender, 3 | p1: 4
        var dwarfOnly = Given.state().hand(0, card(ISENGRIMS_COUNCIL), unit(1, 1)).deck(0, card(MAHAKAM_DEFENDER), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(dwarfOnly, 0);
        assertEquals(List.of(2), options(dwarfOnly), "only a Dwarf to look at");
    }

    @Test
    void callOfTheForestPlaysANonNeutralUnitFromTheDeckAndBoostsIt() {
        // p0: 0 call, 1; deck 2 (1), 3 defender, 4 wolf pack | p1: 5
        var state = Given.state().hand(0, card(CALL_OF_THE_FOREST), unit(1, 1))
                .deck(0, unit(2, 1), card(MAHAKAM_DEFENDER), card(WOLF_PACK)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 3), options(state), "not the Neutral Wolf Pack");
        choose(state, 3);
        choose(state, OWN_MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(5, state.power(3));
    }
}
