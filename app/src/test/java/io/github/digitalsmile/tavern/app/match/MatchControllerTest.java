package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.app.match.browse.CardFilter;
import io.github.digitalsmile.tavern.app.match.history.PlayHistory;
import io.github.digitalsmile.tavern.app.match.hud.MatchResult;
import io.github.digitalsmile.tavern.app.match.input.Target;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event.Conceded;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class MatchControllerTest {

    /// A controller whose human is to play a card in round 1.
    private static MatchController humanTurn(long seed) {
        var session = MatchFixture.vanilla(seed);
        assertTrue(MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlayCard), seed));
        return MatchFixture.controller(session);
    }

    @Test
    void theEndBooksOnceAndItsLinesGoUnderTheResult() {
        var session = MatchFixture.vanilla(12);
        var booked = new ArrayList<Replay>();
        var controller = MatchFixture.controller(session).onEnd(replay -> {
            booked.add(replay);
            return List.of("Score: 40", "Rating: 900 → 884");
        });
        assertTrue(controller.status().result().isEmpty());
        assertEquals(List.of(), booked, "nothing before the end");
        controller.concede();
        assertEquals(List.of("Score: 40", "Rating: 900 → 884"), controller.status().result().orElseThrow().notes());
        controller.status();
        assertEquals(1, booked.size());
        assertEquals(session.replay(), booked.getFirst());
    }

    @Test
    void aMatchOverAlreadyBooksAtOnce() {
        var session = MatchFixture.vanilla(13);
        var controller = MatchFixture.controller(session);
        controller.concede();
        assertEquals(List.of(), controller.status().result().orElseThrow().notes(), "nothing to book without a hook");
        controller.onEnd(replay -> List.of("booked"));
        assertEquals(List.of("booked"), controller.status().result().orElseThrow().notes());
    }

    @Test
    void theAiTurnIsHandedOutOnceAndItsAnswerApplied() {
        var session = MatchFixture.vanilla(11);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var controller = MatchFixture.controller(session);
        var turn = controller.aiTurnIfDue().orElseThrow();
        assertTrue(controller.aiThinking());
        assertTrue(controller.aiTurnIfDue().isEmpty(), "one search at a time");
        long revision = session.revision();
        controller.aiAnswered(turn.revision(), turn.search().get());
        assertEquals(revision + 1, session.revision());
        assertFalse(controller.aiThinking());
    }

    @Test
    void anOpponentMoveAlreadyBeingWorkedOutSurvivesTheHandOff() {
        var session = MatchFixture.vanilla(11);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var controller = MatchFixture.controller(session);
        var turn = controller.aiTurnIfDue().orElseThrow();

        assertTrue(controller.enableAutoplay());
        assertTrue(controller.aiTurnIfDue().isEmpty(), "the existing search still owns this turn");
        controller.aiAnswered(turn.revision(), turn.search().get());
        assertEquals(turn.revision() + 1, session.revision());
        assertTrue(controller.takeChange().isPresent());
        assertTrue(controller.aiTurnIfDue().isPresent());
    }

    @Test
    void aStaleAnswerIsDropped() {
        var session = MatchFixture.vanilla(12);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var controller = MatchFixture.controller(session);
        var turn = controller.aiTurnIfDue().orElseThrow();
        var action = turn.search().get();
        controller.aiAnswered(turn.revision() + 5, action);
        assertEquals(turn.revision(), session.revision(), "an answer for another revision changes nothing");
        assertTrue(controller.aiThinking());
    }

    @Test
    void theMulliganEndsFromItsButton() {
        var session = MatchFixture.vanilla(13);
        MatchFixture.advance(session, legal -> legal.contains(new EndMulligan()), 13);
        var controller = MatchFixture.controller(session);
        assertTrue(controller.status().commands().stream().anyMatch(c -> c.label().equals("Done")));
        controller.command(new EndMulligan());
        assertEquals(0, session.snapshot().mulligansLeft(MatchSession.HUMAN), "the mulligan is over");
        assertTrue(controller.log().stream().noneMatch(String::isBlank));
    }

    @Test
    void aPickedUpCardIsPlayedOnTheClickedRow() {
        var controller = humanTurn(14);
        var state = controller.session().snapshot();
        int card = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        int before = state.zoneSize(MatchSession.HUMAN, Zone.RANGED);
        controller.click(new Target.OnCard(card));
        assertEquals(OptionalInt.of(card), controller.selected());
        assertTrue(controller.status().prompt().startsWith("Click a row to play"), controller.status().prompt());
        controller.click(new Target.OnLane(Lane.PLAYER_RANGED, 0));
        var after = controller.session().snapshot();
        assertEquals(Zone.RANGED, after.zoneOf(card));
        assertEquals(before + 1, after.zoneSize(MatchSession.HUMAN, Zone.RANGED));
        assertTrue(controller.selected().isEmpty());
        assertTrue(controller.log().stream().anyMatch(line -> line.startsWith("You play Card")), controller.log().toString());
    }

    @Test
    void aClickThatDoesNothingSaysWhy() {
        var controller = humanTurn(15);
        controller.click(new Target.OnLane(Lane.PLAYER_MELEE, 0));
        assertTrue(controller.status().message().orElseThrow().contains("pick up a card"));
        controller.click(new Target.Elsewhere());
        assertTrue(controller.status().message().isPresent());
    }

    @Test
    void aLeftClickOnACardThatWouldDoNothingSaysWhyAndOnlyTheRightClickShowsIt() {
        var controller = humanTurn(17);
        var state = controller.session().snapshot();
        int theirs = state.leaderInstance(MatchSession.AI);
        controller.click(new Target.OnCard(theirs));
        assertTrue(controller.inspection().isEmpty(), "a left click never shows a card whole (ADR 0161)");
        assertTrue(controller.status().message().isPresent(), "it says why it did nothing");
        assertTrue(controller.inspect(theirs));
        assertEquals(theirs, controller.inspection().orElseThrow().instanceId());
        controller.closeInspection();
        assertTrue(controller.inspection().isEmpty());
        int hidden = state.cards(MatchSession.AI, Zone.HAND)[0];
        assertFalse(controller.inspect(hidden), "the opponent's hand stays hidden");
        int hand = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        assertTrue(controller.inspect(hand), "a right click shows any visible card");
        assertEquals("your hand", controller.inspection().orElseThrow().where());
    }

    @Test
    void theOpponentsTurnTakesNoClicks() {
        var session = MatchFixture.vanilla(16);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var controller = MatchFixture.controller(session);
        long revision = session.revision();
        controller.click(new Target.Elsewhere());
        assertTrue(session.legalActions().isEmpty(), "the human has nothing to do");
        controller.command(new Pass());
        assertEquals(revision, session.revision());
        assertEquals("Wait for the opponent.", controller.status().message().orElseThrow());
    }

    @Test
    void marksFollowTheSelection() {
        var controller = humanTurn(17);
        var hand = List.of(controller.session().snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0]);
        assertTrue(controller.marks().containsAll(hand), "playable hand cards are marked");
        controller.click(new Target.OnCard(hand.getFirst()));
        assertTrue(controller.marks().isEmpty(), "with a card picked up, the rows take the click");
    }

    @Test
    void anActionsChangeIsHandedOutOnce() {
        var controller = humanTurn(19);
        assertTrue(controller.takeChange().isEmpty(), "nothing happened yet");
        int card = controller.session().snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        controller.click(new Target.OnCard(card));
        assertTrue(controller.takeChange().isEmpty(), "picking up changes nothing");
        controller.click(new Target.OnLane(Lane.PLAYER_MELEE, 0));
        var change = controller.takeChange().orElseThrow();
        assertTrue(change.before().view(card).isPresent());
        assertEquals(Zone.MELEE, change.after().view(card).orElseThrow().zone());
        assertTrue(change.events().stream().anyMatch(e -> e instanceof Event.CardPlayed));
        assertTrue(controller.takeChange().isEmpty(), "once");
    }

    @Test
    void theOpeningGoesFromAnEmptyTableToTheDealtOne() {
        var controller = MatchFixture.controller(MatchFixture.vanilla(20));
        var opening = controller.opening();
        assertEquals(MatchProjection.Table.EMPTY, opening.before());
        assertEquals(controller.table(), opening.after());
        assertTrue(opening.events().stream().anyMatch(e -> e instanceof Event.CoinFlipped), "the coin is tossed");
        assertTrue(opening.events().stream().anyMatch(e -> e instanceof Event.CardDrawn), "and the hands dealt");
        assertTrue(controller.takeChange().isEmpty(), "the opening is not an action's change");
    }

    @Test
    void aDragPicksUpAndSaysWhereTheCardWouldLand() {
        var controller = humanTurn(21);
        var state = controller.session().snapshot();
        int card = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        assertTrue(controller.pickUp(card));
        assertEquals(OptionalInt.of(card), controller.selected());
        assertFalse(controller.holdingSpecial());
        int size = state.zoneSize(MatchSession.HUMAN, Zone.MELEE);
        assertEquals(OptionalInt.of(size), controller.dropIndex(new Target.OnLane(Lane.PLAYER_MELEE, 99)));
        assertTrue(controller.dropIndex(new Target.Elsewhere()).isEmpty());
        controller.putBack();
        assertTrue(controller.selected().isEmpty());
        assertTrue(controller.dropIndex(new Target.OnLane(Lane.PLAYER_MELEE, 0)).isEmpty(), "nothing held");
        int theirs = state.cards(MatchSession.AI, Zone.HAND)[0];
        assertFalse(controller.pickUp(theirs), "not the opponent's cards");
    }

    @Test
    void aSpecialHeldOrAskingIsTheFocusCardAndAUnitIsNot() {
        // The starter decks hold specials that ask for a target (ADR 0154).
        boolean asked = false;
        for (long seed = 1; seed <= 40 && !asked; seed++) {
            var session = MatchFixture.starter(seed);
            if (!MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlaySpecial), seed)) {
                continue;
            }
            var controller = MatchFixture.controller(session);
            assertTrue(controller.focusCard().isEmpty(), "nothing held");
            int special = session.legalActions().stream().filter(a -> a instanceof PlaySpecial)
                    .mapToInt(a -> ((PlaySpecial) a).instanceId()).findFirst().orElseThrow();
            assertTrue(controller.pickUp(special));
            var held = controller.focusCard().orElseThrow();
            assertEquals(special, held.instanceId(), "the special picked up");
            assertEquals(controller.lexicon().name(session.snapshot().def(special).id()), held.name());
            controller.putBack();
            assertTrue(controller.focusCard().isEmpty(), "put back");
            controller.command(new PlaySpecial(special));
            var choice = session.snapshot().pendingChoice();
            if (session.humanToAct() && choice.isPresent() && choice.get().source() == special) {
                assertEquals(special, controller.focusCard().orElseThrow().instanceId(), "its question answered");
                asked = true;
            }
        }
        assertTrue(asked, "a starter special asked a question");
        var units = humanTurn(21);
        int unit = units.session().snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        assertTrue(units.pickUp(unit));
        assertTrue(units.focusCard().isEmpty(), "a unit held is on its way to the board");
    }

    @Test
    void aConcessionEndsTheMatchAsADefeat() {
        var controller = humanTurn(19);
        var session = controller.session();
        controller.concede();
        assertTrue(session.isOver());
        var result = controller.status().result().orElseThrow();
        assertEquals(MatchResult.Verdict.DEFEAT, result.verdict());
        assertTrue(controller.log().contains("You concede the match."), controller.log().toString());
        var change = controller.takeChange().orElseThrow();
        assertTrue(change.events().contains(new Conceded(MatchSession.HUMAN)));
        int lines = controller.log().size();
        controller.concede();
        assertEquals(lines, controller.log().size(), "once is enough");
        assertTrue(session.replay().conceded().isPresent());
    }

    @Test
    void aStandInsTurnShowsNoMarks() {
        var engine = new Engine();
        var setup = new MatchSetup(RuleSet.STANDARD, 20, TestCards.standardDeck0(), TestCards.standardDeck1());
        var session = new MatchSession(engine, setup, new RandomAgent(1), Optional.of(new RandomAgent(2)));
        assertTrue(MatchFixture.controller(session).marks().isEmpty());
    }

    @Test
    void hoverReportsChangesOnly() {
        var controller = humanTurn(18);
        int card = controller.session().snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        assertTrue(controller.hover(OptionalInt.of(card)));
        assertFalse(controller.hover(OptionalInt.of(card)));
        assertTrue(controller.hover(OptionalInt.empty()));
    }

    @Test
    void playedCardsGoToTheHistoryAndAGraveyardCardCanBeSeenWhole() {
        var controller = humanTurn(31);
        var session = controller.session();
        assertTrue(controller.history().isEmpty() || controller.history().size() <= PlayHistory.SHOWN);
        int before = controller.history().size();
        var play = session.legalActions().stream().filter(PlayCard.class::isInstance).findFirst().orElseThrow();
        controller.command(play);
        var history = controller.history();
        assertEquals(Math.min(PlayHistory.SHOWN, before + 1), history.size(), "the card played joins the strip");
        assertEquals(((PlayCard) play).instanceId(), history.getLast().card().instance());
        assertEquals(TableSide.PLAYER, history.getLast().seat());
        int played = ((PlayCard) play).instanceId();
        MatchFixture.advance(session, _ -> session.snapshot().has(played)
                && session.snapshot().zoneOf(played) == Zone.GRAVEYARD, 31);
        assertEquals(Zone.GRAVEYARD, session.snapshot().zoneOf(played), "swept off at the round's end");
        assertTrue(controller.inspect(played), "graveyards are open to both players");
        var browse = controller.graveyard(TableSide.PLAYER, CardFilter.ALL);
        assertTrue(browse.cards().stream().anyMatch(card -> card.instance() == played));
    }
}
