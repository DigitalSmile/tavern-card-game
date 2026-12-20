package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.WITCHER_STUDENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardWayOfTheWitcherCards] (the Way of the Witcher set, ADR 0027). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class NilfgaardWayOfTheWitcherCardsTest {

    @Test
    void ivarSwapsPowerOrWithAdrenalineDamagesByFour() {
        // p0: 0 ivar, 1..3 | p1: 4 (9) melee, 5
        var full = Given.state().hand(0, card(IVAR_EVIL_EYE), unit(1, 1), unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(full, 0, Row.MELEE);
        choose(full, 4);
        assertEquals(9, full.power(0));
        assertEquals(2, full.power(4));

        // p0: 0 ivar, 1 | p1: 2 (9) melee, 3
        var rush = Given.state().hand(0, card(IVAR_EVIL_EYE), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(rush, 0, Row.MELEE);
        choose(rush, 2);
        assertEquals(2, rush.power(0));
        assertEquals(5, rush.power(2));
    }

    @Test
    void gorthurGvaedPlaysAViperWitcherOfChoice() {
        // p0: 0 gorthur, 1 | p1: 2
        var state = Given.state().hand(0, card(GORTHUR_GVAED), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(VIPER_WITCHER_ADEPT, VIPER_WITCHER, VIPER_WITCHER_MENTOR, VIPER_WITCHER_ALCHEMIST),
                options(state));
        choose(state, VIPER_WITCHER_ADEPT);
        choose(state, Row.MELEE.ordinal());
        assertEquals(VIPER_WITCHER_ADEPT, state.def(state.cardAt(0, Zone.MELEE, 0)).id());
    }

    @Test
    void gorthurGvaedPutsAnEnemyGraveyardCardOnTopOfTheirDeck() {
        // p0: 0 gorthur ranged, 1 | p1: 2 graveyard, 3 deck, 4
        var state = Given.state().ranged(0, card(GORTHUR_GVAED)).hand(0, unit(1, 1)).graveyard(1, unit(2, 1))
                .deck(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(2, top(state, 1));
    }

    @Test
    void kolgrimGrowsByTheDeckDifferenceWithOneCardInHand() {
        // p0: 0 kolgrim melee, 1, 2, deck 3, 4 | p1: deck 5..9, 10
        var state = Given.state().melee(0, card(KOLGRIM)).hand(0, unit(1, 1), unit(2, 1)).deck(0, unit(3, 1), unit(4, 1))
                .deck(1, unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1)).hand(1, unit(10, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(1 + 3, state.power(0), "5 - 2 cards");

        // p0: 0 kolgrim melee, 1..3, deck 4 | p1: deck 5, 6, 7, 8
        var crowded = Given.state().melee(0, card(KOLGRIM)).hand(0, unit(1, 1), unit(2, 1), unit(3, 1)).deck(0, unit(4, 1))
                .deck(1, unit(5, 1), unit(6, 1), unit(7, 1)).hand(1, unit(8, 1)).build();
        play(crowded, 1, Row.MELEE);
        assertEquals(1, crowded.power(0), "two cards left in hand");
    }

    @Test
    void warrittPutsTheDearestOrCheapestEnemyCardOnTop() {
        for (var row : Row.values()) {
            // p0: 0 warritt, 1 | p1: deck 2 (cost 4), 3 (cost 9), 4 (cost 6), 5
            var state = Given.state().hand(0, card(WARRITT_THE_ALL_SEEING), unit(1, 1))
                    .deck(1, cost(2, 4), cost(3, 9), cost(4, 6)).hand(1, unit(5, 1)).build();
            play(state, 0, row);
            assertEquals(row == Row.MELEE ? 3 : 2, top(state, 1), row.name());
        }
    }

    @Test
    void viperWitcherBleedsAndWithAdrenalineCopiesTheTargetOntoTheEnemyDeck() {
        // p0: 0 viper, 1 | p1: 2 adept melee, 3 student melee, 4
        var state = Given.state().hand(0, card(VIPER_WITCHER), card(VIPER_WITCHER))
                .melee(1, card(VIPER_WITCHER_ADEPT), card(WITCHER_STUDENT)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(-2, state.vitality(2), "Bleeding (2)");
        assertEquals(VIPER_WITCHER_ADEPT, state.def(top(state, 1)).id());
        assertEquals(1, state.zoneSize(1, Zone.DECK));
    }

    @Test
    void viperWitcherCopiesNoTokenAndNothingWithoutAdrenaline() {
        // p0: 0 viper, 1..7 | p1: 8 student melee, 9 adept melee, 10
        var given = Given.state().hand(0, card(VIPER_WITCHER));
        for (int id = 1; id <= 7; id++) {
            given.hand(0, unit(id, 1));
        }
        var state = given.melee(1, card(WITCHER_STUDENT), card(VIPER_WITCHER_ADEPT)).hand(1, unit(10, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 9);
        assertEquals(0, state.zoneSize(1, Zone.DECK), "seven cards in hand: no Adrenaline 6");

        // p0: 0 viper | p1: 1 student melee, 2
        var token = Given.state().hand(0, card(VIPER_WITCHER)).melee(1, card(WITCHER_STUDENT)).hand(1, unit(2, 1)).build();
        play(token, 0, Row.MELEE);
        choose(token, 1);
        assertEquals(0, token.zoneSize(1, Zone.DECK), "a Token is not copied");
    }

    @Test
    void viperWitcherMentorTakesTheCostOfTheTopOrTheDearestEnemyCard() {
        // p0: 0 mentor, 1..3 | p1: deck 4 (cost 10), 5 (cost 7), 6
        var top = Given.state().hand(0, card(VIPER_WITCHER_MENTOR), unit(1, 1), unit(2, 1), unit(3, 1))
                .deck(1, cost(4, 10), cost(5, 7)).hand(1, unit(6, 1)).build();
        play(top, 0, Row.MELEE);
        assertEquals(7, top.power(0));

        // p0: 0 mentor | p1: deck 1 (cost 10), 2 (cost 7), 3
        var rush = Given.state().hand(0, card(VIPER_WITCHER_MENTOR)).deck(1, cost(1, 10), cost(2, 7)).hand(1, unit(3, 1))
                .build();
        play(rush, 0, Row.MELEE);
        assertEquals(10, rush.power(0));
    }

    @Test
    void viperWitcherAlchemistRevealsAnEnemyDeckUnitOnTheMeleeRow() {
        // p0: 0 alchemist, 1 | p1: deck 2 (6), 3
        var melee = Given.state().hand(0, card(VIPER_WITCHER_ALCHEMIST), unit(1, 1)).deck(1, unit(2, 6))
                .hand(1, unit(3, 1)).build();
        var events = play(melee, 0, Row.MELEE);
        assertEquals(2 + 6, melee.power(0));
        assertTrue(events.stream().anyMatch(e -> e instanceof CardRevealed(int id, _, _) && id == 2), events.toString());

        var ranged = Given.state().hand(0, card(VIPER_WITCHER_ALCHEMIST), unit(1, 1)).deck(1, unit(2, 6))
                .hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(2, ranged.power(0));
    }

    @Test
    void coatedWeaponsSendsTheKilledUnitBackOnTopOfTheEnemyDeck() {
        // p0: 0 coated, 1 | p1: 2 adept melee, 3
        var state = Given.state().hand(0, card(COATED_WEAPONS), unit(1, 1)).melee(1, card(VIPER_WITCHER_ADEPT))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
        assertEquals(VIPER_WITCHER_ADEPT, state.def(top(state, 1)).id());

        // p0: 0 coated, 1 | p1: 2 student melee, 3
        var token = Given.state().hand(0, card(COATED_WEAPONS), unit(1, 1)).melee(1, card(WITCHER_STUDENT))
                .hand(1, unit(3, 1)).build();
        special(token, 0);
        choose(token, 2);
        assertEquals(Zone.GRAVEYARD, token.zoneOf(2), "a Token stays where it fell");
        assertEquals(0, token.zoneSize(1, Zone.DECK));
    }

    private static CardDef cost(int id, int provision) {
        return TestCards.unit(id, 1, Faction.NILFGAARD, CardColor.BRONZE, provision);
    }

    private static int top(GameState state, int player) {
        return state.cardAt(player, Zone.DECK, state.zoneSize(player, Zone.DECK) - 1);
    }

    @Test
    void viperWitcherAdeptGrowsWhenTheOpponentHasMoreDeck() {
        var state = Given.state().melee(0, card(VIPER_WITCHER_ADEPT)).hand(0, unit(1, 1)).hand(1, unit(2, 1))
                .deck(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(5, state.power(0));
    }

    @Test
    void vypperMovesToTheOpponentsGraveyardAtTheEndOfTheRound() {
        // p0: 0 vypper melee, 1 | p1: 2 (passed)
        var state = Given.state().melee(0, card(VYPPER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(List.of(Zone.GRAVEYARD, 1, 1), List.of(state.zoneOf(0), state.sideOf(0), state.owner(0)));
    }

    @Test
    void vypperEatsTheCheapestCardThenReturnsAsASpy() {
        // p0: 0 | p1: graveyard 1 vypper, 2 (cost 5), 3 (cost 4), 4
        var state = Given.state().hand(0, unit(0, 1)).graveyard(1, card(VYPPER),
                unit(2, 1, Faction.NILFGAARD, CardColor.BRONZE, 5), unit(3, 1)).hand(1, unit(4, 1), unit(5, 1))
                .turnOf(1).build();
        play(state, 4, Row.MELEE);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.BANISHED), List.of(state.zoneOf(2), state.zoneOf(3)));

        // p0: 0 | p1: graveyard 1 vypper, 2
        var alone = Given.state().hand(0, unit(0, 1)).graveyard(1, card(VYPPER)).hand(1, unit(2, 1), unit(3, 1))
                .turnOf(1).build();
        play(alone, 2, Row.MELEE);
        assertEquals(0, alone.sideOf(1));
        assertTrue(alone.zoneOf(1).isRow());
        assertTrue(alone.hasStatus(1, Status.SPYING) && alone.hasStatus(1, Status.DOOMED));
    }
}
