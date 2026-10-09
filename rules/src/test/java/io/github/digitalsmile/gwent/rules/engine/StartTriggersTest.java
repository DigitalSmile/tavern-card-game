package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardCreated;
import io.github.digitalsmile.gwent.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownTicked;
import io.github.digitalsmile.gwent.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Turn-start, round-start and game-start abilities, cooldown ticks and row effects through the
/// engine (M2 batch 7). Ids: player 0's cards in the order added, then player 1's.
class StartTriggersTest {

    private final Engine engine = TestScripts.engine();

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> play(GameState state, int id, Row row) {
        return apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
    }

    @Test
    void turnStartAbilitiesRunBeforeThePlayerActsAndNotWhenLocked() {
        // p0: 0 sentry, 1 sentry (melee), 2 | p1: 3, 4
        var state = Given.state().turnOf(1).melee(0, TestScripts.SENTRY, TestScripts.SENTRY).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.addStatus(1, Status.LOCK);
        var events = play(state, 3, Row.MELEE);
        assertEquals(0, state.activePlayer());
        assertEquals(List.of(4, 3), List.of(state.power(0), state.power(1)));
        assertTrue(events.indexOf(new TurnStarted(0)) >= 0);
    }

    @Test
    void cooldownTicksAreEventsThatReactionsSee() {
        // p0: 0 watcher, 1 driller (melee), 2 | p1: 3, 4
        var state = Given.state().turnOf(1).melee(0, TestScripts.WATCHER, TestScripts.DRILLER).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCooldown(1, 1);
        var events = play(state, 3, Row.MELEE);
        assertTrue(events.contains(new CooldownTicked(1, 1, 0)));
        assertEquals(3, state.power(0));
    }

    @Test
    void frostStrikesAtTheStartOfItsOwnersTurnsAndRunsOut() {
        // p0: 0 froster, 1, 2 | p1: 3 (5), 4 (3) melee, 5, 6
        var state = Given.state().hand(0, TestScripts.FROSTER, unit(1, 1), unit(2, 1)).melee(1, unit(3, 5), unit(4, 3))
                .hand(1, unit(5, 1), unit(6, 1)).build();
        apply(state, new PlaySpecial(0));
        var events = apply(state, new Choose(List.of(new RowRef(1, Row.MELEE).code())));
        assertTrue(events.contains(new RowEffectTriggered(1, Row.MELEE, RowEffect.FROST, 1)));
        assertEquals(List.of(3, 3), List.of(state.power(3), state.power(4)));
        play(state, 5, Row.RANGED);
        events = play(state, 1, Row.RANGED);
        assertEquals(List.of(1, 3), List.of(state.power(3), state.power(4)), "a tie hits the first in board order");
        assertTrue(events.contains(new RowEffectEnded(1, Row.MELEE, RowEffect.FROST)));
        assertEquals(Optional.empty(), state.rowEffect(1, Row.MELEE));
    }

    @Test
    void rowEffectsEndWithTheRound() {
        var state = Given.state().melee(0, unit(0, 3)).hand(0, unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .melee(1, unit(5, 3)).deck(1, unit(6, 1), unit(7, 1), unit(8, 1)).passed(1).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.STORM), 2);
        var events = apply(state, new Pass());
        assertTrue(events.contains(new RowEffectEnded(1, Row.MELEE, RowEffect.STORM)));
        assertEquals(Optional.empty(), state.rowEffect(1, Row.MELEE));
    }

    @Test
    void roundStartAbilitiesRunBeforeTheDraws() {
        // p0: 0 echoer (graveyard), 1 (melee), 2 (hand), deck 3, 4, 5 | p1: 6 (melee), deck 7, 8, 9
        var state = Given.state().graveyard(0, TestScripts.ECHOER).melee(0, unit(1, 5)).hand(0, unit(2, 1))
                .deck(0, unit(3, 1), unit(4, 1), unit(5, 1)).melee(1, unit(6, 1))
                .deck(1, unit(7, 1), unit(8, 1), unit(9, 1)).passed(1).build();
        var events = apply(state, new Pass());
        assertEquals(2, state.round());
        assertTrue(events.contains(new MarkedDoomed(0)));
        assertEquals(Zone.HAND, state.zoneOf(0), "on top of the deck before the 3 round draws");
        assertTrue(state.doomedOffBoard(0));
        assertEquals(Zone.DECK, state.zoneOf(3), "the bottom card stays");
    }

    @Test
    void anOffBoardDoomedCardIsBanishedWhenItLeavesTheBoard() {
        // p0: 0 (hand), 1 | p1: 2, 3
        var state = Given.state().hand(0, unit(0, 3), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        state.setDoomedOffBoard(0, true);
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DOOMED), "it shows Doomed on the board");
        apply(state, new Pass());
        apply(state, new Pass());
        assertEquals(Zone.BANISHED, state.zoneOf(0));
    }

    @Test
    void gameStartAbilitiesRunBeforeTheShuffle() {
        var cards = new ArrayList<CardDef>();
        cards.add(TestScripts.PIONEER);
        for (int i = 0; i < 24; i++) {
            cards.add(unit(600 + i, 1 + i % 8));
        }
        var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        var match = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 3, deck, deck));
        var state = match.state();
        var created = match.events().stream().filter(CardCreated.class::isInstance).map(CardCreated.class::cast).toList();
        assertEquals(2, created.size(), "one copy per player");
        assertTrue(match.events().indexOf(created.getFirst()) < match.events().indexOf(new CoinFlipped(state.firstPlayer())));
        int copy = created.getFirst().instanceId();
        assertEquals(TestScripts.PIONEER.id(), state.def(copy).id());
        assertFalse(state.fromStartingDeck(copy));
        assertEquals(26, state.zoneSize(0, Zone.DECK) + state.zoneSize(0, Zone.HAND));
        InvariantChecker.requireValid(state);
    }

    @Test
    void gameStartAbilitiesOfLeaderAbilitiesRunFromTheCommandZone() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 25; i++) {
            cards.add(unit(600 + i, 1 + i % 8));
        }
        var armored = new Deck(TestScripts.ARMORER, TestCards.STRATAGEM, cards);
        var plain = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 3, armored, plain)).state();
        for (int id = 0; id < 25; id++) {
            assertEquals(1, state.armor(id), "player 0's card " + id + " in " + state.zoneOf(id));
        }
        for (int id = 25; id < 50; id++) {
            assertEquals(0, state.armor(id), "player 1's leader has no such ability");
        }
        InvariantChecker.requireValid(state);
    }
}
