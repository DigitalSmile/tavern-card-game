package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.Harness;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.Summon;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.ALZURS_THUNDER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 batch 2. Ids: player 0's cards in the order added, then player 1's.
@Tag("data")
class NorthernRealmsStatusCardsTest {

    @Test
    void sabrinaSpiesThenBlowsUpTheOpponentsRowWhenDestroyed() {
        // p0: 0 sabrina, 1 | p1: 2 (5), 3 (2) melee, 4 thunder, 5
        var state = Given.state().hand(0, card(SABRINA_GLEVISSIG), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 2)).hand(1, card(ALZURS_THUNDER), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.sideOf(0));
        assertTrue(state.hasStatus(0, Status.SPYING));
        assertEquals(1, state.activePlayer());

        special(state, 4);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(0, state.sideOf(0), "back to her owner's graveyard");
        assertEquals(2, state.power(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void blueStripesSummonsItsCopiesFromTheDeck() {
        // p0: 0 commando (board), 1, deck 2 commando, 3, 4 commando | p1: 5
        var state = Given.state().melee(0, card(BLUE_STRIPES_COMMANDO)).hand(0, unit(1, 1))
                .deck(0, card(BLUE_STRIPES_COMMANDO), unit(3, 1), card(BLUE_STRIPES_COMMANDO)).hand(1, unit(5, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(Zone.MELEE, Zone.DECK, Zone.MELEE), List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void kaedweniKnightBoostsWhenSummoned() {
        var state = Given.state().deck(0, card(KAEDWENI_KNIGHT)).build();
        var resolver = new EffectResolver(Harness.REGISTRY, Harness.DATA.pool());
        var produced = new ArrayList<Effect>();
        var events = new ArrayList<Event>();
        resolver.resolve(state, new Summon(9, 0, 0, Row.MELEE), 0, produced, events);
        var fired = new ArrayList<Effect>();
        resolver.resolve(state, produced.getFirst(), 0, fired, events);
        fired.forEach(effect -> resolver.resolve(state, effect, 0, new ArrayList<>(), events));
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(8, state.power(0));
    }

    @Test
    void temerianDrummerBoostsTheUnitToItsRightAtTurnEnd() {
        // p0: 0 drummer, 1 (1) board, 2 | p1: 3
        var state = Given.state().melee(0, card(TEMERIAN_DRUMMER), unit(1, 1)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 2, Row.RANGED);
        assertEquals(2, state.power(1));
    }

    @Test
    void kerackCutthroatMakesAnEnemyBleed() {
        // p0: 0 cutthroat, 1 | p1: 2 (5), 3
        var state = Given.state().hand(0, card(KERACK_CUTTHROAT), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertEquals(-3, state.vitality(2));
        assertEquals(1, state.activePlayer(), "order spent: the turn ended");
    }
}
