package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BOTCHLING;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsUroborosCards] (the Uroboros set, ADR 0030). Ids: player 0's cards in the order added, then
/// player 1's; created cards follow.
@Tag("data")
class NorthernRealmsUroborosCardsTest {

    @Test
    void drakenborgSummonsALockedUnitAndLendsItsBoostAsVitality() {
        // p0: 0 drakenborg, 1, 2 (3) melee, deck 3 (2, boosted to 5) | p1: 4
        var state = Given.state().hand(0, card(DRAKENBORG), unit(1, 1)).melee(0, unit(2, 3)).deck(0, unit(3, 2))
                .hand(1, unit(4, 1)).build();
        state.setPower(3, 5);
        play(state, 0, Row.RANGED);
        choose(state, 3);
        assertEquals(Zone.RANGED, state.zoneOf(3));
        assertTrue(state.hasStatus(3, Status.LOCK));
        apply(state, new Pass());
        order(state, 0);
        choose(state, 2);
        assertEquals(3, state.vitality(2), "the 3 boost the Summoned unit had");
    }

    @Test
    void redanianSecretServiceComesToAnAllyThatGainsAStatus() {
        // p0: 0 secret service deck, 1 bomb, 2 (8) melee | p1: 3
        var state = Given.state().deck(0, card(REDANIAN_SECRET_SERVICE)).hand(0, card(DIMERITIUM_BOMB)).melee(0, unit(2, 8))
                .hand(1, unit(3, 1)).build();
        special(state, 1);
        choose(state, 2);
        assertEquals(Zone.MELEE, state.zoneOf(0), "Veil is a status");

        // p0: 0 secret service deck, 1 secret service melee, 2 bomb, 3 (8) melee | p1: 4
        var controlled = Given.state().deck(0, card(REDANIAN_SECRET_SERVICE)).melee(0, card(REDANIAN_SECRET_SERVICE))
                .hand(0, card(DIMERITIUM_BOMB)).melee(0, unit(3, 8)).hand(1, unit(4, 1)).build();
        special(controlled, 2);
        choose(controlled, 3);
        assertEquals(Zone.DECK, controlled.zoneOf(0), "you already control one");
    }

    @Test
    void redanianAgentBoostsADeckUnit() {
        // p0: 0 agent melee, 1, deck 2 (2) | p1: 3
        var state = Given.state().melee(0, card(REDANIAN_AGENT)).hand(0, unit(1, 1)).deck(0, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 2);
        assertEquals(3, state.power(2));
        assertEquals(2, state.cooldown(0));
    }

    @Test
    void ravanenBoostsTheDeckAndSummonsAPowerMatchOnTheFirstOrder() {
        // p0: 0 ravanen, 1, deck 2, 3, 4 (bronze), 5 (gold) | p1: 6
        var deploy = Given.state().hand(0, card(RAVANEN_KIMBOLT), unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1, Faction.NORTHERN_REALMS, CardColor.GOLD, 9))
                .hand(1, unit(6, 1)).build();
        play(deploy, 0, Row.MELEE);
        assertEquals(List.of(2, 2, 2, 1), List.of(deploy.power(2), deploy.power(3), deploy.power(4), deploy.power(5)));

        // p0: 0 ravanen melee, 1 agent melee (5), 2, deck 3 (5), 4 (5) | p1: 5
        var summon = Given.state().melee(0, card(RAVANEN_KIMBOLT), card(REDANIAN_AGENT)).hand(0, unit(2, 1))
                .deck(0, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        summon.setCharges(1, -1);
        order(summon, 1);
        choose(summon, 3);
        assertEquals(1, summon.zoneSize(0, Zone.DECK), "one 5-power unit was summoned");
        assertEquals(3, summon.zoneSize(0, Zone.MELEE));
    }

    @Test
    void flotsamCreatesAnOrderUnitAndRearmsABronzeOrder() {
        // p0: 0 flotsam, 1 | p1: 2
        var create = Given.state().hand(0, card(FLOTSAM), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(create, 0, Row.RANGED);
        for (int cardId : options(create)) {
            var def = card(cardId);
            assertEquals(List.of(CardType.UNIT, CardColor.BRONZE, Faction.NORTHERN_REALMS),
                    List.of(def.type(), def.color(), def.faction()));
            assertTrue(def.keywords().contains("order"));
        }

        // p0: 0 flotsam ranged, 1 ballista melee, 2 | p1: 3
        var rearm = Given.state().ranged(0, card(FLOTSAM)).melee(0, card(BALLISTA)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        rearm.setCharges(0, 1);
        rearm.setCharges(1, 0);
        order(rearm, 0);
        choose(rearm, 1);
        assertTrue(rearm.hasStatus(1, Status.ZEAL));
        assertTrue(canUseOrder(rearm, 1));
    }

    @Test
    void shipBallistaHitsHarderAfterOtherOrdersAndPassesTheExcessOn() {
        // p0: 0 ship ballista melee, 1 agent melee, 2, deck 3 (2), 4 (2) | p1: 5 (2) melee, 6
        var state = Given.state().melee(0, card(SHIP_BALLISTA), card(REDANIAN_AGENT)).hand(0, unit(2, 1))
                .deck(0, unit(3, 2), unit(4, 2)).melee(1, unit(5, 2)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, -1);
        order(state, 1);
        choose(state, 3);
        order(state, 0);
        choose(state, 5);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5));
        assertEquals(2 + 2, state.power(4), "2 + 2 Orders this turn (its own included) = 4 damage on a 2-power unit");
    }

    @Test
    void princessAddaGrowsOnTheFirstCursedArrivalOfYourTurn() {
        // p0: 0 adda melee, 1 botchling | p1: 2
        var state = Given.state().melee(0, card(PRINCESS_ADDA)).hand(0, card(BOTCHLING)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(5 + 5, state.power(0));
    }

    @Test
    void princessAddaIsImmuneWithDevotion() {
        // p0: 0 adda, 1 (Northern Realms) | p1: 2
        var devoted = Given.state().hand(0, card(PRINCESS_ADDA), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(devoted, 0, Row.MELEE);
        assertTrue(devoted.hasStatus(0, Status.IMMUNITY));

        // p0: 0 adda, 1 (Neutral) | p1: 2
        var neutral = Given.state().hand(0, card(PRINCESS_ADDA), unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .hand(1, unit(2, 1)).build();
        play(neutral, 0, Row.MELEE);
        assertFalse(neutral.hasStatus(0, Status.IMMUNITY));
    }

    @Test
    void dijkstraEchoesBoostsFromOtherAbilitiesInTheDeck() {
        // p0: 0 redanian agent melee, deck 1 dijkstra, 2 | p1: 3
        var state = Given.state().melee(0, card(REDANIAN_AGENT)).deck(0, card(SIGISMUND_DIJKSTRA)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 1);
        assertEquals(4 + 1 + 1, state.power(1));
    }

    @Test
    void dijkstraPlaysABoostedUnitFromTheDeck() {
        // p0: 0 dijkstra melee, deck 1 (3), 2 (3, boosted to 5), 3 | p1: 4
        var state = Given.state().melee(0, card(SIGISMUND_DIJKSTRA)).deck(0, unit(1, 3), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setPower(2, 5);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(2));
    }

    @Test
    void bernardLoredoDuelsARandomEnemy() {
        // p0: 0 bernard (5), 1 | p1: 2 (8), 3
        var state = Given.state().melee(0, card(BERNARD_LOREDO)).hand(0, unit(1, 1)).melee(1, unit(2, 8))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        // 5 → 3, 3 → bernard 2, 2 → 1, 1 → bernard 1, 1 → 0
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(1, state.power(0));
    }

    @Test
    void kingDemavendBanishesThreeAndPlaysCopiesOfThem() {
        // p0: 0 demavend, 1, deck 2, 3, 4, 5 | p1: 6, 7
        var state = Given.state().hand(0, card(KING_DEMAVEND_III), unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 2), unit(4, 1), unit(5, 1)).hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(Zone.BANISHED, Zone.BANISHED, Zone.BANISHED, Zone.DECK),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
        assertEquals(List.of(2, 3, 4), state.remembered(0));
        play(state, 6, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(2, 3, 4), options(state));
        choose(state, 3);
        choose(state, Row.RANGED.ordinal());
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(List.of(3, 2), List.of(state.def(copy).id(), state.power(copy)));
        assertEquals(List.of(2, 4), state.remembered(0));
    }
}
