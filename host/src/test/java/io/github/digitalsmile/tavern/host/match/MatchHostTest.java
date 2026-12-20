package io.github.digitalsmile.tavern.host.match;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.host.fixture.WaitingPlayer;
import io.github.digitalsmile.tavern.host.match.Verdict.Applied;
import io.github.digitalsmile.tavern.host.match.Verdict.Rejected;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event.Conceded;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchHostTest {

    private final Engine engine = new Engine();
    private final MatchSetup setup = new MatchSetup(RuleSet.STANDARD, 11, TestCards.standardDeck0(),
            TestCards.standardDeck1());
    private final WaitingPlayer first = new WaitingPlayer();
    private final WaitingPlayer second = new WaitingPlayer();

    private MatchHost waiting() {
        return MatchHost.builder(engine, setup).seat(Seat.FIRST, first).seat(Seat.SECOND, second).viewSeed(3).start();
    }

    private WaitingPlayer toAct(MatchHost host) {
        return host.toAct() == Seat.FIRST ? first : second;
    }

    @Test
    void twoPlayersFromViewsFinishAMatchThatReplaysToTheSameHash() {
        // given
        var one = new RandomPlayer(1);
        var two = new RandomPlayer(2);
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, one).seat(Seat.SECOND, two).viewSeed(9)
                .audit(InvariantChecker::requireValid).verifyViews(true).start();
        // when
        host.run(10_000);
        // then
        assertTrue(host.over());
        assertTrue(host.result().isPresent());
        var replayed = new ReplayRunner(engine, TestCards.standardCatalog()).run(host.replay());
        assertEquals(host.hash(), replayed.hash());
        assertEquals(host.applied() + 1, one.views().size());
        assertEquals(host.applied() + 1, two.views().size());
        assertEquals(IntStream.rangeClosed(0, host.applied()).boxed().toList(),
                one.views().stream().map(View::sequence).toList());
    }

    @Test
    void aSavedMatchResumesWhereItStoppedAndEndsAsItWouldHave() {
        // given: a whole match of two random players, cut after 30 actions
        var whole = MatchHost.builder(engine, setup).seat(Seat.FIRST, new RandomPlayer(3))
                .seat(Seat.SECOND, new RandomPlayer(4)).viewSeed(9).start();
        whole.run(10_000);
        var actions = whole.replay().actions();
        // when: a new host plays the first 30 again
        var one = new RandomPlayer(5);
        var resumed = MatchHost.builder(engine, setup).seat(Seat.FIRST, one).seat(Seat.SECOND, new RandomPlayer(6))
                .resume(actions.subList(0, 30)).audit(InvariantChecker::requireValid).verifyViews(true).start();
        // then: nobody was asked, every step was seen, and the replay is the cut one
        assertEquals(30, resumed.applied());
        assertEquals(31, one.views().size());
        assertEquals(actions.subList(0, 30), resumed.replay().actions());
        // and the match goes on to its end and replays to its hash
        resumed.run(10_000);
        assertTrue(resumed.over());
        assertEquals(resumed.hash(), new ReplayRunner(engine, TestCards.standardCatalog()).run(resumed.replay()).hash());
    }

    @Test
    void aSavedMatchThatDoesNotGoOnIsRefused() {
        var builder = MatchHost.builder(engine, setup).seat(Seat.FIRST, new RandomPlayer(1))
                .seat(Seat.SECOND, new RandomPlayer(2)).resume(List.of(new Pass(), new Pass(), new Pass()));
        assertThrows(IllegalArgumentException.class, builder::start);
    }

    @Test
    void theOpeningGoesOutBeforeAnybodyIsPrompted() {
        // when
        var host = waiting();
        // then
        assertEquals(1, first.views.size());
        assertEquals(Viewer.FIRST, first.views.getFirst().viewer());
        assertEquals(Viewer.SECOND, second.views.getFirst().viewer());
        assertTrue(first.prompts.isEmpty() && second.prompts.isEmpty());
        assertEquals(0, host.applied());
    }

    @Test
    void aPlayerIsPromptedOnceAndMayAnswerLater() {
        // given
        var host = waiting();
        var player = toAct(host);
        // when
        assertFalse(host.step());
        assertFalse(host.step());
        // then
        assertEquals(1, player.prompts.size());
        var prompt = player.prompts.getFirst();
        assertEquals(host.toAct(), prompt.seat());
        assertEquals(0, prompt.sequence());
        assertTrue(prompt.legalActions().contains(new EndMulligan()));
        // when
        var verdict = host.submit(new Intent(prompt.seat(), prompt.legalActions().getFirst()));
        // then
        assertEquals(new Applied(1), verdict);
        assertEquals(2, first.views.size());
        assertEquals(2, second.views.size());
    }

    @Test
    void aHandOffToAiReplacesTheCurrentPlayersPrompt() {
        var host = waiting();
        assertFalse(host.step());
        var seat = host.toAct();
        var prompt = toAct(host).prompts.getFirst();
        long hash = host.hash();

        host.handOffToAi(seat, (_, _) -> new EndMulligan());

        assertEquals(hash, host.hash());
        assertEquals(0, host.applied());
        assertInstanceOf(Rejected.class, host.submit(new Intent(seat, prompt.legalActions().getLast())));
        var turn = host.deliberation().orElseThrow();
        assertEquals(prompt.sequence(), turn.sequence());
        assertEquals(seat, turn.seat());
        assertEquals(new Applied(1), host.decide(turn, turn.search().get()));
        assertEquals(List.of(new EndMulligan()), host.replay().actions());
    }

    @Test
    void theMulliganOffersTheHandByItsAliases() {
        // given
        var hands = new ArrayList<List<Integer>>();
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, first).seat(Seat.SECOND, second)
                .audit(state -> hands.add(IntStream.of(state.cards(state.activePlayer(), Zone.HAND)).boxed().toList()))
                .start();
        var player = toAct(host);
        host.step();
        // when
        var offered = player.prompts.getFirst().legalActions().stream()
                .filter(Mulligan.class::isInstance).map(action -> ((Mulligan) action).instanceId()).toList();
        // then
        assertEquals(hands.getFirst().size(), offered.size());
        assertTrue(offered.stream().noneMatch(hands.getFirst()::contains), "aliases, not instance ids: " + offered);
        assertInstanceOf(Applied.class, host.submit(new Intent(host.toAct(), new Mulligan(offered.getFirst()))));
    }

    @Test
    void anIntentOfTheSeatNotToActIsRejectedAndChangesNothing() {
        // given
        var host = waiting();
        long hash = host.hash();
        // when
        var verdict = host.submit(new Intent(host.toAct().other(), new EndMulligan()));
        // then
        assertInstanceOf(Rejected.class, verdict);
        assertEquals(hash, host.hash());
        assertEquals(0, host.applied());
        assertEquals(1, first.views.size());
    }

    @Test
    void anIllegalIntentIsRejectedWithTheEnginesReason() {
        // given
        var host = waiting();
        long hash = host.hash();
        // when
        var verdict = host.submit(new Intent(host.toAct(), new Pass()));
        // then
        assertEquals(new Rejected("only allowed in phase " + Phase.PLAYING + ", current phase is " + Phase.MULLIGAN),
                verdict);
        assertEquals(hash, host.hash());
    }

    @Test
    void anIntentNamingNoCardIsRejected() {
        // given
        var host = waiting();
        // when
        var verdict = host.submit(new Intent(host.toAct(), new Mulligan(1 << 21)));
        // then
        assertInstanceOf(Rejected.class, verdict);
        assertEquals(0, host.applied());
    }

    @Test
    void anIntentAfterTheEndIsRejected() {
        // given
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, new RandomPlayer(4))
                .seat(Seat.SECOND, new RandomPlayer(5)).start();
        host.run(10_000);
        // when
        var verdict = host.submit(new Intent(Seat.FIRST, new Pass()));
        // then
        assertEquals(new Rejected("the match is over"), verdict);
        assertFalse(host.step());
    }

    @Test
    void theHostRunsACharacterUntilAPlayerIsToAct() {
        // given
        var player = new WaitingPlayer();
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, new CharacterOccupant(new RandomAgent(8)))
                .seat(Seat.SECOND, player).start();
        // when
        int applied = 0;
        while (!host.over() && player.prompts.size() < 3) {
            applied += host.run(1_000);
            if (host.toAct() == Seat.SECOND && !host.over()) {
                var prompt = player.prompts.getLast();
                host.submit(new Intent(Seat.SECOND, prompt.legalActions().getLast()));
                applied++;
            }
        }
        // then
        assertEquals(applied, host.applied());
        assertEquals(host.applied() + 1, player.views.size());
        assertTrue(player.prompts.stream().allMatch(prompt -> prompt.seat() == Seat.SECOND));
    }

    @Test
    void watchersGetTheirViewerOfEveryStepAndTheAuditTheRealState() {
        // given
        var spectator = new ArrayList<View>();
        var audits = new ArrayList<Integer>();
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, new RandomPlayer(6))
                .seat(Seat.SECOND, new RandomPlayer(7)).watch(Viewer.SPECTATOR, spectator::add)
                .audit(state -> audits.add(state.turn())).start();
        // when
        host.run(10_000);
        // then
        assertEquals(host.applied() + 1, spectator.size());
        assertTrue(spectator.stream().allMatch(view -> view.viewer() == Viewer.SPECTATOR));
        assertEquals(host.applied() + 1, audits.size());
    }

    @Test
    void aCharactersDecisionIsWorkedOutElsewhereAndAStaleAnswerDropped() {
        // given
        var seen = new ArrayList<View>();
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, new CharacterOccupant(new RandomAgent(1)))
                .seat(Seat.SECOND, new CharacterOccupant(new RandomAgent(2))).watch(Viewer.FIRST, seen::add).start();
        var deliberation = host.deliberation().orElseThrow();
        // when
        var action = deliberation.search().get();
        var verdict = host.decide(deliberation, action);
        // then
        assertEquals(new Applied(1), verdict);
        assertEquals(List.of(action), host.replay().actions());
        assertEquals(2, seen.size());
        assertEquals(new Rejected("the deliberation is stale"), host.decide(deliberation, action));
        assertEquals(1, host.applied());
    }

    /// A random agent that watches: it counts the actions it hears and the times it was asked to ponder.
    private static final class Watching implements Agent {

        private final RandomAgent agent = new RandomAgent(5);
        final List<Action> heard = new ArrayList<>();
        int pondered;
        int seat = -1;

        @Override
        public Action choose(GameState state, List<Action> legal) {
            return agent.choose(state, legal);
        }

        @Override
        public boolean watches() {
            return true;
        }

        @Override
        public void observed(GameState before, Action action, GameState after) {
            assertNotEquals(before.hash(), after.hash());
            heard.add(action);
        }

        @Override
        public void ponder(GameState state, int me, BooleanSupplier stop) {
            pondered++;
            seat = me;
        }
    }

    @Test
    void aWatchingCharacterHearsEveryActionAndPondersWhileAPlayerIsToAct() {
        // given
        var watching = new Watching();
        var player = new WaitingPlayer();
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, player)
                .seat(Seat.SECOND, new CharacterOccupant(watching)).start();
        // when: the player is to act
        host.run(1_000);
        var pondering = host.pondering().orElseThrow();
        pondering.think().accept(() -> true);
        // then
        assertEquals(Seat.SECOND, pondering.seat());
        assertEquals(1, watching.pondered);
        assertEquals(1, watching.seat);
        // and every action applied, the player's and its own, is heard
        while (!host.over()) {
            host.submit(new Intent(Seat.FIRST, player.prompts.getLast().legalActions().getFirst()));
            host.run(1_000);
        }
        assertEquals(host.replay().actions(), watching.heard);
        assertTrue(host.deliberation().isEmpty() || host.pondering().isEmpty(), "never both");
    }

    @Test
    void aCharacterThatDoesNotWatchNeitherHearsNorPonders() {
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, new WaitingPlayer())
                .seat(Seat.SECOND, new CharacterOccupant(new RandomAgent(2))).start();
        host.run(1_000);
        assertTrue(host.pondering().isEmpty());
    }

    @Test
    void thereIsNothingToDeliberateWhileAPlayerIsToAct() {
        var host = waiting();
        assertTrue(host.deliberation().isEmpty());
    }

    @Test
    void aViewEndsWithTheTableAsItsViewerSeesIt() {
        // given
        var host = waiting();
        // when
        var mine = first.views.getFirst().snapshot();
        var theirs = second.views.getFirst().snapshot();
        // then
        assertEquals(mine.cards(0, Zone.HAND).length, theirs.cards(0, Zone.HAND).length);
        for (int alias : mine.cards(0, Zone.HAND)) {
            assertTrue(mine.knows(alias));
            assertFalse(theirs.knows(alias));
        }
        assertEquals(host.toAct().player(), mine.activePlayer());
        assertEquals(mine.leaderInstance(1), theirs.leaderInstance(1));
    }

    @Test
    void aSeatConcedesOutOfTurnAndTheOtherWins() {
        // given
        var host = waiting();
        var other = host.toAct().other();
        // when
        var verdict = host.concede(other);
        // then
        assertEquals(new Applied(1), verdict);
        assertTrue(host.over());
        assertEquals(Optional.of(other == Seat.FIRST ? Outcome.PLAYER_1_WINS : Outcome.PLAYER_0_WINS), host.result());
        var last = first.views.getLast();
        assertEquals(List.of(new Conceded(other.player()), new MatchEnded(host.result().orElseThrow(), 0, 0)),
                last.events());
        assertTrue(last.snapshot().isOver());
        assertEquals(OptionalInt.of(other.player()), host.replay().conceded());
        assertEquals(new Rejected("the match is over"), host.concede(other.other()));
        assertFalse(host.step());
    }

    @Test
    void aConcessionMakesADeliberationStale() {
        var host = MatchHost.builder(engine, setup).seat(Seat.FIRST, new CharacterOccupant(new RandomAgent(1)))
                .seat(Seat.SECOND, new CharacterOccupant(new RandomAgent(2))).start();
        var deliberation = host.deliberation().orElseThrow();
        host.concede(Seat.SECOND);
        assertEquals(new Rejected("the deliberation is stale"), host.decide(deliberation, deliberation.search().get()));
        var replayed = new ReplayRunner(engine, TestCards.standardCatalog()).run(host.replay(), true);
        assertEquals(host.hash(), replayed.hash());
    }

    @Test
    void bothSeatsMustBeFilled() {
        var builder = MatchHost.builder(engine, setup).seat(Seat.FIRST, first);
        assertThrows(IllegalStateException.class, builder::start);
    }

    @Test
    void theSameSeedsGiveTheSameViews() {
        assertEquals(views(9), views(9));
        assertFalse(views(9).equals(views(10)));
    }

    private List<View> views(long viewSeed) {
        var player = new RandomPlayer(1);
        MatchHost.builder(engine, setup).seat(Seat.FIRST, player).seat(Seat.SECOND, new RandomPlayer(2))
                .viewSeed(viewSeed).start().run(10_000);
        return player.views();
    }

    @Test
    void aTimeoutPlaysForThePromptedPlayerOnly() {
        // given a match in its mulligan, nobody prompted yet
        var host = waiting();
        var seat = host.toAct();
        assertInstanceOf(Rejected.class, host.timeout(seat), "not prompted yet");
        host.step();
        var player = toAct(host);
        assertEquals(1, player.prompts.size());
        // when the other Seat's or the prompted Seat's time runs out
        assertInstanceOf(Rejected.class, host.timeout(seat.other()));
        int before = host.applied();
        assertInstanceOf(Applied.class, host.timeout(seat));
        // then the host kept the prompted player's hand for them
        assertEquals(before + 1, host.applied());
        assertEquals(new EndMulligan(), host.replay().actions().getLast());
        assertInstanceOf(Rejected.class, host.timeout(seat), "answered");
    }

    @Test
    void aMatchOfTimeoutsEnds() {
        var host = waiting();
        assertEquals(Phase.MULLIGAN, host.phase());
        while (!host.over()) {
            host.step();
            assertInstanceOf(Applied.class, host.timeout(host.toAct()));
        }
        assertEquals(Phase.MATCH_OVER, host.phase());
        assertInstanceOf(Rejected.class, host.timeout(Seat.FIRST));
        var replayed = new ReplayRunner(engine, TestCards.standardCatalog()).run(host.replay());
        assertEquals(host.hash(), replayed.hash());
    }
}
