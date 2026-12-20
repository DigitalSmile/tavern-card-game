package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.Chosen;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.TurnEnded;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectFlowTest {

    private final EngineHarness harness = EngineHarness.testScripts();

    @Test
    void aTargetedDeployWaitsForTheChoiceThenResolvesAndEndsTheTurn() {
        // p0: 0 striker, 1 spare | p1: 2 (5), 3 (2), 4 in hand
        var state = Given.state().hand(0, TestScripts.STRIKER, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 2)).hand(1, unit(4, 1)).turnOf(0).build();

        var played = harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(List.of(new CardPlayed(0, 0, TestScripts.STRIKER.id(), Row.MELEE, 0),
                new AbilityTriggered(0, Trigger.DEPLOY),
                new ChoiceRequested(0, 0, List.of(2, 3))), played);
        assertEquals(List.of(new Choose(List.of(2)), new Choose(List.of(3))), harness.engine().legalActions(state));
        assertThrows(IllegalActionException.class, () -> harness.engine().apply(state, new Pass()));
        assertThrows(IllegalActionException.class, () -> harness.engine().apply(state, new Choose(List.of(1))));

        var chosen = harness.apply(state, new Choose(List.of(3)));
        assertEquals(new Chosen(0, 0, 3), chosen.getFirst());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(List.of(new TurnEnded(0), new TurnStarted(1)), chosen.subList(chosen.size() - 2, chosen.size()));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void aDeployWithoutTargetsFizzles() {
        var state = Given.state().hand(0, TestScripts.STRIKER, unit(1, 1)).hand(1, unit(2, 1)).turnOf(0).build();
        var events = harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        assertTrue(events.stream().noneMatch(ChoiceRequested.class::isInstance));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void resolutionIsDepthFirst() {
        // Bomber damages p1's units by 2 in board order: martyr (2) dies first, and its Deathwish
        // boosts the other unit (2 -> 3) before that unit's damage resolves, so it survives at 1.
        var state = Given.state().hand(0, TestScripts.BOMBER, unit(1, 1))
                .melee(1, TestScripts.MARTYR, unit(3, 2)).hand(1, unit(4, 1)).turnOf(0).build();
        harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(1, state.power(3));
    }

    @Test
    void zealOrdersWithChargesKeepTheTurnOpenUntilSpent() {
        var state = Given.state().hand(0, TestScripts.ZEALOT, unit(1, 1)).hand(1, unit(2, 1)).turnOf(0).build();
        harness.apply(state, new PlayCard(0, Row.RANGED, 0));
        assertEquals(0, state.activePlayer(), "a usable order keeps the turn open");
        assertEquals(List.of(new UseOrder(0), new EndTurn()), harness.engine().legalActions(state));
        assertThrows(IllegalActionException.class, () -> harness.engine().apply(state, new PlayCard(1, Row.MELEE, 0)));
        assertThrows(IllegalActionException.class, () -> harness.engine().apply(state, new Pass()));

        assertEquals(new OrderUsed(0, 0, 1), harness.apply(state, new UseOrder(0)).getFirst());
        assertEquals(4, state.power(0));
        var last = harness.apply(state, new UseOrder(0));
        assertEquals(5, state.power(0));
        assertEquals(0, state.charges(0));
        assertTrue(last.contains(new TurnEnded(0)), "spent: the turn ends by itself");
    }

    @Test
    void endTurnEndsAnOpenTurn() {
        var state = Given.state().hand(0, TestScripts.ZEALOT, unit(1, 1)).hand(1, unit(2, 1)).turnOf(0).build();
        harness.apply(state, new PlayCard(0, Row.RANGED, 0));
        var events = harness.apply(state, new EndTurn());
        assertEquals(List.of(new TurnEnded(0), new TurnStarted(1)), events);
        assertEquals(2, state.charges(0));
    }

    @Test
    void aSingleUseOrderWaitsOneTurnWithoutZeal() {
        // p0: 0 ballista, 1, 2 | p1: 3, 4
        var state = Given.state().hand(0, TestScripts.BALLISTA, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 2), unit(4, 2)).turnOf(0).build();
        harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(1, state.activePlayer(), "no Zeal: the order is not usable, the turn ends");
        harness.apply(state, new PlayCard(3, Row.MELEE, 0));

        assertTrue(harness.engine().legalActions(state).contains(new UseOrder(0)));
        harness.apply(state, new UseOrder(0));
        harness.apply(state, new Choose(List.of(3)));
        assertEquals(1, state.power(3));
        assertEquals(0, state.activePlayer(), "orders do not end the turn");
        assertFalse(harness.engine().legalActions(state).contains(new UseOrder(0)), "spent");
        assertTrue(harness.engine().legalActions(state).contains(new Pass()));
    }

    @Test
    void cooldownOrdersTickOnTheOwnersTurnAndRespectTheirRow() {
        var state = Given.state().melee(0, TestScripts.DRILLER).ranged(0, TestScripts.DRILLER)
                .hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).turnOf(0).build();
        state.setCharges(0, -1);
        state.setCharges(1, -1);
        assertFalse(harness.engine().legalActions(state).contains(new UseOrder(1)), "Order (Melee) on the ranged row");

        harness.apply(state, new UseOrder(0));
        assertEquals(1, state.cooldown(0));
        assertFalse(harness.engine().legalActions(state).contains(new UseOrder(0)));
        harness.apply(state, new PlayCard(2, Row.MELEE, 1));
        assertEquals(1, state.cooldown(0), "the opponent's turn does not tick");
        harness.apply(state, new PlayCard(4, Row.MELEE, 0));
        assertEquals(0, state.cooldown(0));
        assertTrue(harness.engine().legalActions(state).contains(new UseOrder(0)));
    }

    @Test
    void lockedUnitsCannotUseOrders() {
        var state = Given.state().melee(0, TestScripts.DRILLER).hand(0, unit(1, 1)).hand(1, unit(2, 1)).turnOf(0).build();
        state.setCharges(0, -1);
        state.addStatus(0, Status.LOCK);
        var error = assertThrows(IllegalActionException.class, () -> harness.engine().apply(state, new UseOrder(0)));
        assertTrue(error.reason().contains("locked"));
    }

    @Test
    void specialCardsGoToTheGraveyardAndResolve() {
        // p0: 0 thunder, 1 unscripted special, 2 | p1: 3 (6), 4
        var state = Given.state().hand(0, TestScripts.THUNDER, TestScripts.UNSCRIPTED_SPECIAL, unit(2, 1))
                .melee(1, unit(3, 6)).hand(1, unit(4, 1)).turnOf(0).build();
        var legal = harness.engine().legalActions(state);
        assertTrue(legal.contains(new PlaySpecial(0)));
        assertFalse(legal.contains(new PlaySpecial(1)));
        assertFalse(legal.contains(new PlayCard(0, Row.MELEE, 0)), "specials are not placed on rows");
        assertThrows(IllegalActionException.class, () -> harness.engine().apply(state, new PlaySpecial(1)));

        var events = harness.apply(state, new PlaySpecial(0));
        assertEquals(new SpecialPlayed(0, 0, TestScripts.THUNDER.id()), events.getFirst());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        harness.apply(state, new Choose(List.of(3)));
        assertEquals(1, state.power(3));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void spawnedDoomedTokensAreBanishedAtRoundEnd() {
        var state = Given.state().hand(0, TestScripts.SUMMONER).turnOf(0).passed(1).build();
        harness.apply(state, new PlayCard(0, Row.RANGED, 0));
        // hand empty: p0 auto-passes, both passed, the round ends
        int token = state.instanceCount() - 1;
        assertEquals(TestScripts.TOKEN, state.def(token));
        assertEquals(Zone.BANISHED, state.zoneOf(token));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(2, state.round());
    }

    @Test
    void aDeathwishChoiceGoesToTheDyingUnitsControllerAndBack() {
        // p0: 0 striker, 1 (3), 2 | p1: 3 avenger (2), 4
        var state = Given.state().hand(0, TestScripts.STRIKER).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .melee(1, TestScripts.AVENGER).hand(1, unit(4, 1)).turnOf(0).build();
        harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        var killed = harness.apply(state, new Choose(List.of(3)));
        assertEquals(new ChoiceRequested(1, 3, List.of(0, 1)), killed.getLast());
        assertEquals(1, state.activePlayer());
        assertEquals(List.of(new Choose(List.of(0)), new Choose(List.of(1))), harness.engine().legalActions(state));

        var answered = harness.apply(state, new Choose(List.of(1)));
        assertEquals(1, state.power(1));
        assertEquals(List.of(new TurnEnded(0), new TurnStarted(1)), answered.subList(answered.size() - 2, answered.size()));
    }

    @Test
    void aStateWithAPendingChoiceCopiesAndHashesLikeAnyOther() {
        var state = Given.state().hand(0, TestScripts.STRIKER, unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .turnOf(0).build();
        harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        var copy = state.copy();
        assertEquals(state.hash(), copy.hash());
        harness.apply(copy, new Choose(List.of(2)));
        assertNotEquals(state.hash(), copy.hash());
        assertEquals(5, state.power(2), "the original is untouched");
        assertTrue(state.pendingChoice().isPresent());
    }
}
