package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsWayOfTheWitcherCards.GRIFFIN_WITCHER;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralWayOfTheWitcherCards] (the Way of the Witcher set, ADR 0027). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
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

    @Test
    void triangleBoostsAlliesAndDamagesEnemiesByProvision() {
        // p0: 0 triangle, 1 triangle, 2 (1) melee | p1: 3 (9) melee, 4, 5
        var state = Given.state().hand(0, card(TRIANGLE_WITHIN_A_TRIANGLE), card(TRIANGLE_WITHIN_A_TRIANGLE))
                .melee(0, unit(2, 1)).melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(5, state.power(2));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(5, state.power(3));
    }

    @Test
    void leoCountsAlliedWitchersHimselfIncluded() {
        var state = Given.state().hand(0, card(LEO), unit(1, 1)).melee(0, card(LEO)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(6, state.power(0));
    }

    @Test
    void geraltQuenPlaysAWitcherAndShieldsIt() {
        var state = Given.state().hand(0, card(GERALT_QUEN)).deck(0, card(LEO)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.SHIELD));
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertTrue(state.hasStatus(1, Status.SHIELD));
    }

    @Test
    void alzurSpawnsARandomUnitOfTheSpellsCostThreeTimes() {
        // p0: 0 alzur (melee), 1 tremors, 2 tremors | p1: 3, 4 (20) ranged
        var state = Given.state().melee(0, card(ALZUR)).hand(0, card(STAMMELFORDS_TREMORS), card(STAMMELFORDS_TREMORS))
                .hand(1, unit(3, 1)).ranged(1, unit(4, 20)).build();
        int spawned = state.instanceCount();
        special(state, 1);
        // the first card made is Alzur's; a spawned unit's own abilities may make more (ADR 0115)
        assertEquals(Zone.MELEE, state.zoneOf(spawned));
        assertEquals(6, state.def(spawned).provision(), "the Spell's provision cost");
        assertEquals(1, state.counter(0));

        state.setCounter(0, 3);
        if (state.activePlayer() == 0) {
            apply(state, new EndTurn()); // the spawned unit may have a usable Order
        }
        play(state, 3, Row.MELEE);
        int instances = state.instanceCount();
        special(state, 2);
        // other cards may make tokens meanwhile (an Endrega Queen's Drones): none of the Spell's cost is new
        for (int id = instances; id < state.instanceCount(); id++) {
            assertNotEquals(6, state.def(id).provision(), "no Counter left: nothing spawned");
        }
    }

    @Test
    void maxiiMayShuffleThenSendsACardToTheBottom() {
        // p0: 0 maxii, 1, deck 2, 3, 4 (top) | p1: 5
        var keep = Given.state().hand(0, card(MAXII_VAN_DEKKAR), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        var shuffle = keep.copy();
        play(keep, 0, Row.MELEE);
        assertEquals(List.of(ChoiceKind.OPTION, EffectContext.YES_NO),
                List.of(keep.pendingChoice().orElseThrow().kind(), options(keep)));
        choose(keep, 0);
        assertEquals(List.of(4, 3, 2), options(keep));
        choose(keep, 4);
        assertEquals(List.of(4, 2, 3), List.of(keep.cardAt(0, Zone.DECK, 0), keep.cardAt(0, Zone.DECK, 1),
                keep.cardAt(0, Zone.DECK, 2)));
        play(shuffle, 0, Row.MELEE);
        assertTrue(choose(shuffle, 1).contains(new DeckShuffled(0)));
        choose(shuffle, options(shuffle).getFirst());
        assertTrue(shuffle.pendingChoice().isEmpty());
    }
}
