package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.PlacementRequested;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Leader abilities, stratagems, "Whenever …" reactions, playing from the deck and shuffling
/// into the deck. Ids: player 0's cards in the order added, then player 1's, then the command
/// zone (leader, stratagem per player).
class CommandAndReactionTest {

    private final Engine engine = TestScripts.engine();

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void theCoinFlipWinnerStartsWithTheStratagemOnTheMeleeRowAndLeadersHaveTheirCharges() {
        var deck0 = new Deck(TestScripts.COMMANDER, TestScripts.ADVANTAGE, TestCards.standardDeck0().cards());
        var deck1 = new Deck(TestScripts.COMMANDER, TestScripts.ADVANTAGE, TestCards.standardDeck1().cards());
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 3, deck0, deck1)).state();
        int first = state.firstPlayer();
        int stratagem = state.stratagemInstance(first);
        assertEquals(Zone.MELEE, state.zoneOf(stratagem));
        assertEquals(1, state.charges(stratagem));
        assertEquals(Zone.COMMAND, state.zoneOf(state.stratagemInstance(GameState.opponent(first))));
        assertEquals(List.of(2, 2), List.of(state.charges(state.leaderInstance(0)), state.charges(state.leaderInstance(1))));
        apply(state, new EndMulligan());
        apply(state, new EndMulligan());
        var legal = engine.legalActions(state);
        assertTrue(legal.contains(new UseOrder(stratagem)), "usable from the first turn");
        assertTrue(legal.contains(new UseLeader()));
        assertEquals(0, state.score(first), "a stratagem is not a unit");
    }

    @Test
    void leaderChargesCanBeSpentBackToBackAndKeepTheTurnOpen() {
        // p0: 0 (1) board, 1 | p1: 2 | command: 3 leader p0
        var state = Given.state().leader(0, TestScripts.COMMANDER).melee(0, unit(1, 1)).hand(0, unit(9, 1))
                .hand(1, unit(2, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        apply(state, new UseLeader());
        apply(state, new Choose(List.of(0)));
        apply(state, new UseLeader());
        apply(state, new Choose(List.of(0)));
        assertEquals(5, state.power(0));
        assertEquals(0, state.charges(leader));
        assertFalse(engine.legalActions(state).contains(new UseLeader()));
        assertEquals(0, state.activePlayer(), "the leader does not end the turn");
    }

    @Test
    void aUsableLeaderKeepsTheTurnOpenAfterTheCard() {
        var state = Given.state().leader(0, TestScripts.COMMANDER).hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(state.leaderInstance(0), 1);
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(List.of(new UseLeader(), new EndTurn()), engine.legalActions(state));
    }

    @Test
    void aPlacedStratagemUsesItsOrderOnUnits() {
        // p0: 0 stratagem (melee), 1 (2) melee, 2 | p1: 3
        var state = Given.state().melee(0, TestScripts.ADVANTAGE, unit(1, 2)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        apply(state, new UseOrder(0));
        assertEquals(List.of(1), state.pendingChoice().orElseThrow().options(), "units only");
        apply(state, new Choose(List.of(1)));
        assertEquals(7, state.power(1));
        assertEquals(7, state.score(0));
    }

    @Test
    void reactionsToPlaysComeBeforeTheDeployAndOnlyForTheReactingPlayer() {
        // p0: 0 cheerleader (board), 1 striker, 2 | p1: 3 (5) board, 4, 5
        var state = Given.state().melee(0, TestScripts.CHEERLEADER).hand(0, TestScripts.STRIKER, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(4, state.power(0), "boosted before the Deploy asks for its target");
        assertTrue(state.pendingChoice().isPresent());
        apply(state, new Choose(List.of(3)));
        apply(state, new PlayCard(4, Row.MELEE, 1));
        assertEquals(4, state.power(0), "the opponent's play does not count");
        state.addStatus(0, Status.LOCK);
        apply(state, new PlayCard(2, Row.MELEE, 2));
        assertEquals(4, state.power(0), "Locked: no reactions");
    }

    @Test
    void boostReactionsChainIntoRandomDamage() {
        // p0: 0 spark (board), 1 | p1: 2, 3 (5 each) board, 4; the leader ability boosts the spark
        var state = Given.state().leader(0, TestScripts.COMMANDER).melee(0, TestScripts.SPARK).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        long rngBefore = state.rng().state();
        apply(state, new UseLeader());
        apply(state, new Choose(List.of(0)));
        assertEquals(4, state.power(0));
        assertEquals(9, state.power(2) + state.power(3), "one random enemy took 1 damage");
        assertTrue(state.rng().state() != rngBefore, "the pick used the match PRNG");
    }

    @Test
    void losingAShieldAndUsingOrdersTriggerReactions() {
        // p0: 0 bulwark, 1 drummer (board), 2 zealot, 3 | p1: 4 striker, 5
        var state = Given.state().melee(0, TestScripts.BULWARK, TestScripts.DRUMMER).hand(0, TestScripts.ZEALOT, unit(3, 1))
                .hand(1, TestScripts.STRIKER, unit(5, 1)).build();
        state.addStatus(0, Status.SHIELD);
        apply(state, new PlayCard(2, Row.RANGED, 0));
        apply(state, new UseOrder(2));
        assertEquals(3, state.power(1), "drummer: an allied order was used");
        apply(state, new EndTurn());
        apply(state, new PlayCard(4, Row.MELEE, 0));
        apply(state, new Choose(List.of(0)));
        assertFalse(state.hasStatus(0, Status.SHIELD));
        assertEquals(5, state.power(0), "bulwark: lost its Shield, boosted by 2");
    }

    @Test
    void playingAUnitFromTheDeckAsksForItsRowAndRunsItsDeploy() {
        // p0: 0 decree, 1, deck 2 striker, 3 special | p1: 4 (5) board, 5
        var state = Given.state().hand(0, TestScripts.DECREE, unit(1, 1)).deck(0, TestScripts.STRIKER, TestScripts.THUNDER)
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        apply(state, new PlaySpecial(0));
        assertEquals(List.of(2), state.pendingChoice().orElseThrow().options(), "deck units only");
        var asked = apply(state, new Choose(List.of(2)));
        assertEquals(new PlacementRequested(0, 2, List.of(Row.MELEE, Row.RANGED)), asked.getLast());
        assertTrue(state.pendingChoice().orElseThrow().placement());
        apply(state, new Choose(List.of(Row.RANGED.ordinal())));
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(List.of(4), state.pendingChoice().orElseThrow().options(), "the striker's Deploy runs");
        apply(state, new Choose(List.of(4)));
        assertEquals(2, state.power(4));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void shufflingIntoTheDeckResetsTheCard() {
        // p0: 0 deserter, 1, deck 2, 3 | p1: 4
        var state = Given.state().hand(0, TestScripts.DESERTER, unit(1, 1)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        state.setPower(0, 9);
        apply(state, new UseOrder(0));
        assertEquals(Zone.DECK, state.zoneOf(0));
        assertEquals(2, state.power(0));
        assertFalse(state.hasBoardData(0));
        assertEquals(3, state.zoneSize(0, Zone.DECK));
    }
}
