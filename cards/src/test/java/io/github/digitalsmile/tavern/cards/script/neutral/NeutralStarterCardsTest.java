package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.GERALT_OF_RIVIA;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 batch 7: row effects, start-of-turn and start-of-round abilities, two-step
/// choices and the top of the deck.
@Tag("data")
class NeutralStarterCardsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();
    private static final int ENEMY_RANGED = new RowRef(1, Row.RANGED).code();

    /// Plays row-effect special `cardId` on player 1's melee row and returns the state.
    private static GameState rowEffect(int cardId) {
        var state = Given.state().hand(0, card(cardId), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        special(state, 0);
        assertEquals(List.of(ENEMY_MELEE, ENEMY_RANGED), options(state));
        choose(state, ENEMY_MELEE);
        return state;
    }

    @Test
    void weatherCardsCoverAnEnemyRowThatStrikesAtTheStartOfItsOwnersTurn() {
        var frost = rowEffect(BITING_FROST);
        assertEquals(Optional.of(RowEffect.FROST), frost.rowEffect(1, Row.MELEE));
        assertEquals(2, frost.rowEffectTurns(1, Row.MELEE), "one of 3 turns already struck");
        assertEquals(7, frost.power(2));
        assertEquals(Optional.of(RowEffect.FOG), rowEffect(IMPENETRABLE_FOG).rowEffect(1, Row.MELEE));
        assertEquals(Optional.of(RowEffect.RAIN), rowEffect(TORRENTIAL_RAIN).rowEffect(1, Row.MELEE));
        var storm = rowEffect(SKELLIGE_STORM);
        assertEquals(List.of(1, 8), List.of(storm.rowEffectTurns(1, Row.MELEE), storm.power(2)));
        var dream = rowEffect(DRAGONS_DREAM);
        assertEquals(List.of(2, 9), List.of(dream.rowEffectTurns(1, Row.MELEE), dream.power(2)));
    }

    @Test
    void avallachSpawnsAndPlaysAWeatherCardOfYourChoice() {
        var state = Given.state().hand(0, card(AVALLACH)).melee(1, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(BITING_FROST, IMPENETRABLE_FOG, TORRENTIAL_RAIN), options(state));
        choose(state, IMPENETRABLE_FOG);
        choose(state, ENEMY_MELEE);
        assertEquals(Optional.of(RowEffect.FOG), state.rowEffect(1, Row.MELEE));
    }

    @Test
    void tempestPlaysEveryCopyOfTheChosenWeatherFromTheDeck() {
        // p0: 0 tempest, 1; deck 2 frost, 3 frost, 4 fog | p1: 5
        var state = Given.state().hand(0, card(TEMPEST), unit(1, 1))
                .deck(0, card(BITING_FROST), card(BITING_FROST), card(IMPENETRABLE_FOG)).hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, BITING_FROST);
        choose(state, ENEMY_MELEE);
        choose(state, ENEMY_RANGED);
        assertEquals(Optional.of(RowEffect.FROST), state.rowEffect(1, Row.MELEE));
        assertEquals(Optional.of(RowEffect.FROST), state.rowEffect(1, Row.RANGED));
        assertEquals(Zone.DECK, state.zoneOf(4));
    }

    @Test
    void berengarLeavesWhenNoWitcherSharesHisRow() {
        // p0: 0 berengar (melee), 1 | p1: 2, 3
        var alone = Given.state().turnOf(1).melee(0, card(BERENGAR)).hand(0, unit(1, 1)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        play(alone, 2, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, alone.zoneOf(0));
        var company = Given.state().turnOf(1).melee(0, card(BERENGAR), card(GERALT_OF_RIVIA)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(company, 3, Row.MELEE);
        assertEquals(Zone.MELEE, company.zoneOf(0));
    }

    @Test
    void phoenixRisesFromTheGraveyardAsAHatchlingThatBecomesPhoenix() {
        // p0: 0 phoenix (graveyard), 1 (melee), 2; deck 3, 4, 5 | p1: 6 (melee); deck 7, 8, 9
        var state = Given.state().graveyard(0, card(PHOENIX)).melee(0, unit(1, 5)).hand(0, unit(2, 1))
                .deck(0, unit(3, 1), unit(4, 1), unit(5, 1)).melee(1, unit(6, 1)).deck(1, unit(7, 1), unit(8, 1), unit(9, 1))
                .passed(1).build();
        apply(state, new Pass());
        assertEquals(Zone.BANISHED, state.zoneOf(0));
        int hatchling = state.instanceCount() - 1;
        assertEquals(PHOENIX_HATCHLING, state.def(hatchling).id());
        assertEquals(0, state.sideOf(hatchling));
        assertTrue(state.zoneOf(hatchling).isRow());
        while (state.phase() != Phase.PLAYING || state.activePlayer() != 0) {
            apply(state, new EndMulligan());
        }
        order(state, hatchling);
        assertEquals(List.of(PHOENIX, 5), List.of(state.def(hatchling).id(), state.power(hatchling)));
    }

    @Test
    void phoenixGainsVitalityWhenPlayed() {
        var state = Given.state().hand(0, card(PHOENIX)).hand(1, unit(1, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(6, 4), List.of(state.power(0), state.vitality(0)));
    }

    @Test
    void redHazeHitsANeighbourOfTheChosenEnemyByItsPower() {
        // p0: 0 red haze, 1 | p1: 2 (5), 3 (3), 4 (7) melee, 5 (9) ranged, 6
        var state = Given.state().hand(0, card(RED_HAZE), unit(1, 1)).melee(1, unit(2, 5), unit(3, 3), unit(4, 7))
                .ranged(1, unit(5, 9)).hand(1, unit(6, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 3, 4), options(state), "a unit without neighbours can't be chosen");
        choose(state, 2);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void fisherKingPutsAnyDeckCardOnTop() {
        var state = Given.state().hand(0, card(FISHER_KING)).deck(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        assertEquals(1, state.cardAt(0, Zone.DECK, 1));
    }

    @Test
    void travelingMerchantCyclesACard() {
        // p0: 0 merchant, 1; deck 2 | p1: 3
        var state = Given.state().hand(0, card(TRAVELING_MERCHANT), unit(1, 1)).deck(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(List.of(1, 1), List.of(state.zoneSize(0, Zone.HAND), state.zoneSize(0, Zone.DECK)));
    }

    @Test
    void theLastWishPlaysOneOfTheTopTwoAndBanishesTheOther() {
        // p0: 0 last wish, 1; deck 2, 3, 4 (top) | p1: 5
        var state = Given.state().hand(0, card(THE_LAST_WISH), unit(1, 1)).deck(0, unit(2, 1), unit(3, 4), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(4, 3), options(state));
        choose(state, 3);
        choose(state, Row.MELEE.ordinal());
        assertEquals(List.of(Zone.MELEE, Zone.BANISHED, Zone.DECK),
                List.of(state.zoneOf(3), state.zoneOf(4), state.zoneOf(2)));
    }

    @Test
    void mastercraftedSpearCarriesTheExcessToAnotherEnemy() {
        // p0: 0 spear, 1 | p1: 2 (2), 3 (9), 4
        var state = Given.state().hand(0, card(MASTERCRAFTED_SPEAR), unit(1, 1)).melee(1, unit(2, 2), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(5, state.power(3));
        assertEquals(List.of(), Arrays.stream(state.cards(1, Zone.GRAVEYARD)).boxed().filter(id -> id == 3).toList());
    }
}
