package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.WITCHER_STUDENT;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralWayOfTheWitcherCards.*;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.GRIFFIN_WITCHER;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 slice 15 (the Way of the Witcher set, ADR 0027). Ids: player 0's cards in
/// the order added, then player 1's; created cards follow.
@Tag("data")
class NeutralWayOfTheWitcherCardsTest {

    @Test
    void snowdropDrawsTwoGrowsOnEachDrawAndShufflesTwoBack() {
        // p0: 0 snowdrop, 1, deck 2, 3 (top) | p1: 4
        var state = Given.state().hand(0, card(SNOWDROP), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        assertEquals(6, state.power(0), "2 + 2 per drawn card");
        assertEquals(List.of(1, 3, 2), options(state), "the hand after both draws");
        choose(state, 1);
        choose(state, 3);
        assertEquals(List.of(2), List.of(state.cards(0, Zone.HAND)[0]));
        assertEquals(2, state.zoneSize(0, Zone.DECK));
        assertEquals(Zone.DECK, state.zoneOf(1));
    }

    @Test
    void snowdropShufflesBackOnlyWhatArrived() {
        // p0: 0 snowdrop, 1, deck 2 | p1: 3
        var state = Given.state().hand(0, card(SNOWDROP), unit(1, 1)).deck(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        assertEquals(4, state.power(0));
        choose(state, 2);
        assertTrue(state.pendingChoice().isEmpty(), "one card drawn, one shuffled back");
        assertEquals(1, state.zoneSize(0, Zone.HAND));
    }

    @Test
    void cosimoTurnsBothNeighboursIntoUnitsCostingOneMore() {
        // p0: 0 cosimo, 1 (cost 4) melee, 2 (cost 6) melee, 3 (cost 4) melee | p1: 4
        var state = Given.state().hand(0, card(COSIMO_MALASPINA))
                .melee(0, unit(1, 3, Faction.NEUTRAL, CardColor.BRONZE, 4), unit(2, 3, Faction.NEUTRAL, CardColor.BRONZE, 6),
                        unit(3, 3, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 1));
        assertEquals(CardType.UNIT, state.def(1).type());
        assertEquals(5, state.def(1).provision());
        assertEquals(7, state.def(2).provision());
        assertEquals(4, state.def(3).provision(), "not adjacent");
    }

    @Test
    void idarranCopiesTheFirstSpawnedUnitOfEachTurn() {
        // p0: 0 idarran melee, 1 mutation, 2 mutation, 3, deck 4 griffin witcher, 5 griffin witcher | p1: 6, 7
        var state = Given.state().melee(0, card(IDARRAN_OF_ULIVO))
                .hand(0, card(SELECTIVE_MUTATION), card(SELECTIVE_MUTATION), unit(3, 1))
                .deck(0, card(GRIFFIN_WITCHER), card(GRIFFIN_WITCHER)).hand(1, unit(6, 1), unit(7, 1)).build();
        special(state, 1);
        choose(state, 4);
        choose(state, 3);
        assertEquals(3, state.zoneSize(0, Zone.MELEE), "Idarran, a Student and its copy");
        assertEquals(1, state.zoneSize(0, Zone.RANGED), "the second Spawn of the turn isn't copied");
        int copy = state.cardAt(0, Zone.MELEE, 2);
        assertEquals(WITCHER_STUDENT, state.def(copy).id());
        assertEquals(1, state.power(copy));
        assertTrue(state.hasStatus(copy, Status.DOOMED));

        apply(state, new Pass());
        special(state, 2);
        choose(state, 5);
        choose(state, state.cards(0, Zone.HAND)[0]);
        assertEquals(5, state.zoneSize(0, Zone.MELEE), "a new turn, a new copy");
    }

    @Test
    void selectiveMutationDrawsAnAdrenalineCardAndSpawnsTwoStudents() {
        // p0: 0 mutation, 1, deck 2 swallow, 3 griffin witcher | p1: 4
        var state = Given.state().hand(0, card(SELECTIVE_MUTATION), unit(1, 1)).deck(0, card(SWALLOW), card(GRIFFIN_WITCHER))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(3), options(state), "cards with Adrenaline");
        choose(state, 3);
        assertEquals(List.of(1, 3), options(state));
        choose(state, 1);
        assertEquals(Zone.HAND, state.zoneOf(3));
        assertEquals(Zone.DECK, state.zoneOf(1));
        for (var row : Row.values()) {
            assertEquals(WITCHER_STUDENT, state.def(state.cardAt(0, row.zone(), 0)).id());
        }
    }

    @Test
    void madocComesToTheBombFromTheDeckOrTheGraveyard() {
        for (var zone : List.of(Zone.DECK, Zone.GRAVEYARD)) {
            // p0: 0 madoc, 1 bomb | p1: 2 (10) melee, 3
            var state = (zone == Zone.DECK ? Given.state().deck(0, card(MADOC)) : Given.state().graveyard(0, card(MADOC)))
                    .hand(0, card(DIMERITIUM_BOMB)).melee(1, unit(2, 10)).hand(1, unit(3, 1)).build();
            special(state, 1);
            assertTrue(state.zoneOf(0) == Zone.MELEE || state.zoneOf(0) == Zone.RANGED, zone + ": " + state.zoneOf(0));
        }
    }

    @Test
    void madocLeavesACataclysmOnTheOppositeRowAndDies() {
        // p0: 0 madoc ranged, 1 | p1: 2 ranged, 3
        var state = Given.state().ranged(0, card(MADOC)).hand(0, unit(1, 1)).ranged(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(Optional.of(RowEffect.CATACLYSM), state.rowEffect(1, Row.RANGED));
        assertEquals(1, state.rowEffectTurns(1, Row.RANGED));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
    }
}
