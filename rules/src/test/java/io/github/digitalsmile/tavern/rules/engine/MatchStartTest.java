package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganStarted;
import io.github.digitalsmile.tavern.rules.event.Event.RoundStarted;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class MatchStartTest {

    private final Engine engine = new Engine();

    private static MatchSetup setup(long seed) {
        return new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(), TestCards.standardDeck1());
    }

    @Test
    void coinFlipDealsTenCardsAndOpensTheWinnersMulligan() {
        // when
        var match = engine.newMatch(setup(42));
        // then
        var state = match.state();
        var events = match.events();
        int first = state.firstPlayer();
        int second = opponent(first);
        assertEquals(new CoinFlipped(first), events.get(0));
        int stratagem = state.stratagemInstance(first);
        assertEquals(new CardMoved(stratagem, first, Zone.COMMAND, first, Zone.MELEE, 0), events.get(1),
                "the coin flip winner's stratagem goes to their melee row");
        assertEquals(new RoundStarted(1, first), events.get(2));
        for (int i = 0; i < 10; i++) {
            assertEquals(first, assertInstanceOf(CardDrawn.class, events.get(3 + i)).player());
            assertEquals(second, assertInstanceOf(CardDrawn.class, events.get(13 + i)).player());
        }
        assertEquals(new MulliganStarted(first, 3), events.getLast());
        assertEquals(24, events.size());
        assertEquals(Zone.COMMAND, state.zoneOf(state.stratagemInstance(second)));
        assertEquals(Phase.MULLIGAN, state.phase());
        assertEquals(1, state.round());
        assertEquals(first, state.activePlayer());
        assertEquals(first, state.roundStarter());
        assertEquals(3, state.mulligansLeft(first));
        assertEquals(2, state.mulligansLeft(second));
        for (int p = 0; p < 2; p++) {
            assertEquals(10, state.zoneSize(p, Zone.HAND));
            assertEquals(15, state.zoneSize(p, Zone.DECK));
        }
        assertEquals(List.of(), InvariantChecker.check(state));
    }

    @Test
    void sameSeedGivesTheSameMatch() {
        var a = engine.newMatch(setup(7));
        var b = engine.newMatch(setup(7));
        assertEquals(a.state().hash(), b.state().hash());
        assertEquals(a.events(), b.events());
        assertNotEquals(a.state().hash(), engine.newMatch(setup(8)).state().hash());
    }

    @Test
    void bothPlayersWinTheCoinFlipForSomeSeed() {
        var firsts = new HashSet<Integer>();
        IntStream.range(0, 32).forEach(seed -> firsts.add(engine.newMatch(setup(seed)).state().firstPlayer()));
        assertEquals(2, firsts.size());
    }

    @Test
    void decksAreShuffled() {
        var state = engine.newMatch(setup(42)).state();
        int[] hand = state.cards(0, Zone.HAND);
        // unshuffled, the hand would be the last ten list entries (instance ids 15..24) in reverse order
        int[] unshuffled = IntStream.iterate(24, i -> i - 1).limit(10).toArray();
        assertFalse(Arrays.equals(unshuffled, hand));
    }

    @Test
    void smallDeckSkipsTheMissingDraws() {
        // given
        var setup = new MatchSetup(RuleSet.STANDARD, 1, TestCards.units(1, 4), TestCards.units(50, 12));
        // when
        var match = engine.newMatch(setup);
        // then
        long skipped = match.events().stream()
                .filter(e -> e instanceof DrawSkipped(int player, DrawSkipped.Reason reason)
                        && player == 0 && reason == DrawSkipped.Reason.DECK_EMPTY)
                .count();
        assertEquals(6, skipped);
        assertEquals(4, match.state().zoneSize(0, Zone.HAND));
        assertEquals(10, match.state().zoneSize(1, Zone.HAND));
    }
}
